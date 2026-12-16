package com.newzkl.platform.base.biz.account.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.newzkl.platform.base.biz.account.infrastructure.dao.MemberDAO;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.dao.IdGeneratorMapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.IdGeneratorDO;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoStock;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.BitSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig.ALPHABET;

/** 单实例会员号占用索引。已发号码永久保留，会员表仅用于定时修补。 */
@Component
@RequiredArgsConstructor
public class MemberNoStockImpl implements MemberNoStock {
    private final IdGeneratorMapper ledger;
    private final MemberDAO members;
    private final BitSet used = new BitSet();
    private final Set<String> pending = new HashSet<>();
    private final Set<String> dirty = new LinkedHashSet<>();
    private boolean restored;
    private String repairCursor = "";

    @EventListener(ApplicationReadyEvent.class)
    public synchronized void restore() {
        if (restored) {
            return;
        }
        String cursor = "";
        while (true) {
            List<String> page = ledger.memberNumbersAfter(cursor);
            if (page.isEmpty()) {
                restored = true;
                return;
            }
            page.forEach(number -> used.set(index(number)));
            cursor = page.getLast();
        }
    }

    // 5 位和 6 位分别占用独立区间，避免按字符串保存数千万条明细。
    private static int index(String number) {
        if ((number.length() != 6 && number.length() != 7) || number.charAt(0) != 'U') {
            throw new IllegalArgumentException("会员号格式错误");
        }
        int value = 0;
        for (int i = 1; i < number.length(); i++) {
            int digit = ALPHABET.indexOf(number.charAt(i));
            if (digit < 0) {
                throw new IllegalArgumentException("会员号包含非法字符");
            }
            value = (value << 5) | digit;
        }
        return number.length() == 6 ? value : (1 << 25) + value;
    }

    @Override
    public synchronized List<String> available(List<String> candidates) {
        restore();
        return candidates.stream().filter(no -> !used.get(index(no)) && !pending.contains(no)).toList();
    }

    @Override
    public synchronized boolean tryTake(String number) {
        restore();
        if (used.get(index(number)) || !pending.add(number)) {
            return false;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    synchronized (MemberNoStockImpl.this) {
                        pending.remove(number);
                    }
                }
            });
        }
        return true;
    }

    void confirm(String number) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    markUsed(number);
                }
            });
        } else {
            markUsed(number);
        }
    }

    private synchronized void markUsed(String number) {
        int bit = index(number);
        pending.remove(number);
        if (!used.get(bit)) {
            used.set(bit);
            dirty.add(number);
        }
    }

    /** 每轮检查一页未注销会员，扫到末尾后从头检查，覆盖迟到的提交和历史补号。 */
    @Scheduled(initialDelayString = "${id.generator.initial-delay-ms:5000}", fixedDelayString = "${id.generator.refresh-ms:10000}")
    public void synchronize() {
        restore();
        try {
            List<String> page = members.activeNumbersAfter(repairCursor);
            page.forEach(this::markUsed);
            repairCursor = page.isEmpty() ? "" : page.getLast();
        } finally {
            flush();
        }
    }

    /** 批量写入期间允许继续发号，仅在写成功后移除待同步记录。 */
    private void flush() {
        while (true) {
            List<String> batch;
            synchronized (this) {
                batch = dirty.stream().limit(500).toList();
            }
            if (batch.isEmpty()) {
                return;
            }
            ledger.recordMemberNumbers(batch.stream().map(number -> {
                var row = new IdGeneratorDO();
                row.setId(IdWorker.getId());
                row.setGeneratorKey(IdGeneratorMapper.MEMBER_PREFIX + number);
                return row;
            }).toList());
            synchronized (this) {
                dirty.removeAll(batch);
            }
        }
    }
}
