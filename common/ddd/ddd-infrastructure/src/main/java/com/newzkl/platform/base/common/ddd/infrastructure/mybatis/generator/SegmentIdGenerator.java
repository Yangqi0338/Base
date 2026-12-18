package com.newzkl.platform.base.common.ddd.infrastructure.mybatis.generator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.Generator;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.dao.IdGeneratorMapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.IdGeneratorDO;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfigSource;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoStock;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.ObjectProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

/** 主备号段只在独立事务提交后发布。重启丢弃未用序号，不回收。 */
public class SegmentIdGenerator implements Generator {
    private final IdGeneratorMapper mapper;
    private final BusinessType type;
    private final int step;
    private final TransactionTemplate transaction;
    private long cursor;
    private long end;
    private long consumed;
    private Segment standby;

    private record Segment(long start, long end) {}

    SegmentIdGenerator(IdGeneratorMapper mapper, PlatformTransactionManager manager, BusinessType type, int step) {
        if (step <= 0) {
            throw new IllegalArgumentException("号段步长必须为正数");
        }
        this.mapper = mapper;
        this.type = type;
        this.step = step;
        transaction = new TransactionTemplate(manager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public synchronized Long nextId(Object entity) {
        if (cursor == end) {
            advance();
        }
        consumed++;
        return ++cursor;
    }

    /** 查看下个序号，用来确定本批靓号的长度。 */
    synchronized long nextSequence() {
        if (cursor == end) {
            advance();
        }
        return cursor + 1;
    }

    /** 增量回写统计，始终保留已预留的数据库上限。 */
    synchronized void flushUsage() {
        if (consumed == 0) {
            return;
        }
        int count = mapper.update(null, new LambdaUpdateWrapper<IdGeneratorDO>()
                .setSql("used_count = COALESCE(used_count, 0) + " + consumed)
                .eq(IdGeneratorDO::getGeneratorKey, type.name()));
        if (count != 1) {
            throw new IllegalStateException("发号统计更新失败：" + type);
        }
        consumed = 0;
    }

    private void advance() {
        Segment next = standby == null ? reserve() : standby;
        cursor = next.start() - 1;
        end = next.end();
        standby = null;
    }

    /** 仅补空槽；定时任务未运行或备段用尽时由 nextId 同步兜底。 */
    synchronized void preload() {
        if (cursor == end) {
            advance();
        }
        if (standby == null && end < limit()) {
            standby = reserve();
        }
    }

    long limit() {
        return Long.MAX_VALUE;
    }

    private Segment reserve() {
        IdGeneratorDO row = transaction.execute(status -> {
            ensureRow(mapper, type);
            int updated = mapper.update(null, new LambdaUpdateWrapper<IdGeneratorDO>()
                    .setSql("current_value = current_value + " + step)
                    .set(IdGeneratorDO::getUpdateTime, LocalDateTime.now())
                    .eq(IdGeneratorDO::getGeneratorKey, type.name())
                    .lt(IdGeneratorDO::getCurrentValue, limit()));
            if (updated != 1) {
                throw new PlatformException(BaseErrorCode.CUSTOM, "号段耗尽或更新失败：" + type);
            }
            return mapper.selectOne(byType(type));
        });
        long start = row.getCurrentValue() - step + 1;
        if (start < 1 || start > limit()) {
            throw new PlatformException(BaseErrorCode.CUSTOM, "号段越界：" + type);
        }

        return new Segment(start, Math.min(row.getCurrentValue(), limit()));
    }

    static LambdaQueryWrapper<IdGeneratorDO> byType(BusinessType type) {
        return new LambdaQueryWrapper<IdGeneratorDO>().eq(IdGeneratorDO::getGeneratorKey, type.name());
    }

    static void ensureRow(IdGeneratorMapper mapper, BusinessType type) {
        if (mapper.selectOne(byType(type)) != null) {
            return;
        }
        IdGeneratorDO init = new IdGeneratorDO();
        init.setGeneratorKey(type.name());
        init.setCurrentValue(0L);
        init.setUpdateTime(LocalDateTime.now());
        try {
            mapper.insert(init);
        } catch (DuplicateKeyException concurrentInsert) {
            // 其他实例已初始化，后续按唯一 key 更新并检查行数。
        }
    }

    @Override
    public String nextUUID(Object... entity) {
        String result = nextId(entity).toString();
        int len = getLength(entity);
        return len > 0 ? result.substring(0, Math.min(len, result.length())) : result;
    }

    /** 按枚举统一注册和预热，单个业务失败不影响其他业务。 */
    @Slf4j
    @Component
    @EnableScheduling
    @RequiredArgsConstructor
    public static class Registrar {
        private final IdGeneratorMapper mapper;
        private final PlatformTransactionManager manager;
        private final Map<BusinessType, SegmentIdGenerator> generators = new EnumMap<>(BusinessType.class);

        @Value("${id.generator.step:1000}")
        private int step;

        @Autowired
        private ObjectProvider<MemberNoConfigSource> configSources;
        @Autowired
        private ObjectProvider<MemberNoStock> stocks;
        @Value("${id.generator.member-no.pretty-pool-size:100}")
        private int poolSize = 100;

        @PostConstruct
        public void register() {
            for (BusinessType type : BusinessType.values()) {
                if (type.isDbSegment()) {
                    SegmentIdGenerator generator = type == BusinessType.MEMBER_NO
                            ? new MemberNoGenerator(mapper, manager, step)
                            : new SegmentIdGenerator(mapper, manager, type, step);
                    if (generator instanceof MemberNoGenerator member && configSources != null) {
                        member.configure(configSources::getIfAvailable, stocks::getIfAvailable, poolSize);
                    }
                    generators.put(type, generator);
                    BusinessCodeUtil.addSequence(type, generator);
                }
            }
        }

        @EventListener(ApplicationReadyEvent.class)
        @Scheduled(initialDelayString = "${id.generator.initial-delay-ms:5000}", fixedDelayString = "${id.generator.refresh-ms:10000}")
        public void refresh() {
            generators.forEach((type, generator) -> {
                try {
                    if (generator instanceof MemberNoGenerator member) {
                        member.refreshDictionary();
                    }
                    generator.preload();
                    generator.flushUsage();
                } catch (RuntimeException ex) {
                    log.error("预取号段失败：{}", type, ex);
                }
            });
        }
    }
}
