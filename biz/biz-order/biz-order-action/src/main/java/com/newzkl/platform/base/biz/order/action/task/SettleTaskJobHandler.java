package com.newzkl.platform.base.biz.order.action.task;

import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.enums.SettleRecordTypeEnum;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.ExecuteSettleRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.facade.SupplierSettleReq;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 每日结算 job (9402 裁决: 两功能合并为单 job)
 *
 * <p>① 结算"昨天"的结算单: 重构单头/明细 → 待结算订单置已结算 → 供应商打款;
 * ② 今天 {@code settle_order} 有数据则创建当天"空结算单"并 append 已有金额。</p>
 *
 * @author fang
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SettleTaskJobHandler {

    /**
     * job 成功返回码
     */
    private static final String SUCCESS = "SUCCESS";

    private final SettleDomain settleDomain;
    private final SettleRepository settleRepository;
    private final PayApi payApi;

    /**
     * 每日结算 (两功能)
     *
     * @param param job 参数 (未使用)
     * @return 执行结果
     */
    @XxlJob("settle")
    public ReturnT<String> settle(String param) {
        LocalDate today = LocalDate.now();
        // dev/test 当天结算, 配合每分钟 XXL 触发; 生产仍结算昨天
        LocalDate settleDate = SecurityContextHolder.isDev() ? today : today.minusDays(1);
        settleYesterday(settleDate);
        createTodayEmptySettleRecord(today);
        return new ReturnT<>(SUCCESS);
    }

    /**
     * 兼容旧 xxl-job 配置: 原"完成后N天"job 已并入 {@link #settle(String)}
     *
     * @param param job 参数
     * @return 执行结果
     */
    @XxlJob("settleOrderType2")
    public ReturnT<String> settleOrderType2(String param) {
        return settle(param);
    }

    /**
     * ① 结算昨天的结算单 (正向 + 反向)
     *
     * @param settleDate 归属结算日 (昨天)
     */
    private void settleYesterday(LocalDate settleDate) {
        List<SettleRecordDTO> recordList = new ArrayList<>();
        recordList.addAll(settleRepository.settleRecordListByDate(settleDate, SettleRecordTypeEnum.NORMAL.getCode()));
        recordList.addAll(settleRepository.settleRecordListByDate(settleDate, SettleRecordTypeEnum.REVERSE.getCode()));
        for (SettleRecordDTO settleRecord : recordList) {
            try {
                ExecuteSettleRes res = settleDomain.settleSettleRecord(settleRecord.getId());
                Money settleMoney = res.getSettleMoneyTotal();
                if (settleMoney == null || settleMoney.isNull() || settleMoney.getCent() == 0) {
                    continue;
                }
                log.info("开始打款:settleRecordId:{}, supplierId:{}, settleMoney:{}",
                        settleRecord.getId(), settleRecord.getSupplierId(), settleMoney);
                SupplierSettleReq supplierSettleReq = new SupplierSettleReq();
                supplierSettleReq.setAccountId(settleRecord.getSupplierId());
                supplierSettleReq.setSettleAmount(settleMoney);
                supplierSettleReq.setJoinSettleOrderNo(res.getSettleRecordCode());
                payApi.supplierSettle(supplierSettleReq);
            } catch (Exception e) {
                // 单笔失败不影响其它供应商; 结算单保持原状, 次日或人工重跑可重试
                log.error("结算昨日结算单失败, settleRecordId:" + settleRecord.getId(), e);
            }
        }
        log.info("昨日结算完成, 日期:{}, 单数:{}", settleDate, recordList.size());
    }

    /**
     * ② 今天有 settle_order 数据则创建当天空结算单 (并按已有金额 append)
     *
     * @param settleDate 今天
     */
    private void createTodayEmptySettleRecord(LocalDate settleDate) {
        SettleOrderQuery query = new SettleOrderQuery();
        query.setSettleDate(settleDate);
        query.setSettleStateList(List.of(0));
        List<SettleOrder> settleOrderList = settleRepository.settleOrderList(query);
        if (settleOrderList.isEmpty()) {
            log.info("今日无待结算订单, 日期:{}", settleDate);
            return;
        }
        Map<String, SettleOrder> groupMap = new LinkedHashMap<>();
        for (SettleOrder settleOrder : settleOrderList) {
            groupMap.putIfAbsent(settleOrder.getSupplierId() + "#" + settleOrder.getSettleScene(), settleOrder);
        }
        for (Map.Entry<String, SettleOrder> entry : groupMap.entrySet()) {
            try {
                // appendSettlement 内部保证结算单存在 (无则建空单) 并重构金额/明细
                settleDomain.appendSettlement(entry.getValue());
            } catch (Exception e) {
                log.error("创建/追加今日结算单失败:" + entry.getKey(), e);
            }
        }
        log.info("今日结算单创建/追加完成, 日期:{}, 供应商组数:{}", settleDate, groupMap.size());
    }
}
