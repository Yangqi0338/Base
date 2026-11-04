package com.newzkl.platform.base.biz.order.action.task;

import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.ExecuteSettleRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.facade.SupplierSettleReq;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 结算 job (102: 由自然日驱动改为按各供应商结算日驱动)
 *
 * <p>口径: {@code settle_order.settleDate} 是"本行在哪一天结算" —— 由到期日经该供应商的账单周期
 * (MONTH_ONLY 每月N日 / GOODS_AUDIT 商品审核后每N日) 推算而来。故到期条件是
 * {@code settleDate <= 今天} 且未结算, 而非"归属日等于昨天"。这样账单日顺延、job 停跑补账
 * 都自然被覆盖。</p>
 *
 * <p>日级之上还有一道时刻门禁: 结算单的 {@code settleTime} 未结算时是"计划结算时刻",
 * 未到点不结。真实账期下计划时刻为账单日零点, 与日级条件等价; 测试环境用账期覆盖
 * ({@code platform.settle.override-period}) 把它调到小时/分钟级, 即可验证"到点才结"。</p>
 *
 * <p>不再单独"创建当天空结算单": 结算单在待结算行落库时已由 {@code appendSettlement} 建好并归档,
 * job 只负责重建金额、执行结算与打款。</p>
 *
 * @author KC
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
     * 到期结算: 重建结算单 → 置已结算 → 打款
     *
     * @param param job 参数 (未使用)
     * @return 执行结果
     */
    @XxlJob("settle")
    public ReturnT<String> settle(String param) {
        LocalDate today = LocalDate.now();
        List<SettleOrder> dueList = settleRepository.settleOrderList(dueQuery(today)).stream()
                .filter(order -> order.getSettleDate() != null)
                .toList();
        if (dueList.isEmpty()) {
            log.info("无到期待结算订单, 日期:{}", today);
            return new ReturnT<>(SUCCESS);
        }
        // 按 (供应商, 结算日, 场景) 归组: 一组一张结算单
        Map<String, SettleOrder> groups = new LinkedHashMap<>();
        for (SettleOrder order : dueList) {
            groups.putIfAbsent(order.getSupplierId() + "#" + order.getSettleDate() + "#" + order.getSettleScene(), order);
        }
        // 先重建结算单, 保证单头/明细为最新并回填 settleRecordId
        groups.values().forEach(this::appendQuietly);
        groups.values().forEach(this::settleOne);
        log.info("到期结算处理完成, 日期:{}, 结算单组数:{}", today, groups.size());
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
     * 构造到期查询
     *
     * <p>只做日级粗筛。dev 放开结算日上界是为了联调期能捞到账单日在未来的行,
     * 但捞到不等于会结 —— {@link #settleOne} 仍按计划结算时刻门禁,
     * 故测试环境要立刻结算, 需把 {@code platform.settle.override-period} 调到分钟级。</p>
     *
     * @param today 今天
     * @return 查询条件
     */
    private SettleOrderQuery dueQuery(LocalDate today) {
        SettleOrderQuery query = new SettleOrderQuery();
        query.setSettled(CommonEnum.YesOrNo.NO);
        if (!SecurityContextHolder.isDev()) {
            query.setSettleDates(new LocalDate[]{null, today});
        }
        return query;
    }

    /**
     * 重建单组结算单, 失败只记日志不影响其他组
     *
     * @param settleOrder 该组任一代表行 (取其供应商/结算日/场景)
     */
    private void appendQuietly(SettleOrder settleOrder) {
        try {
            settleDomain.appendSettlement(settleOrder);
        } catch (Exception e) {
            log.error("重建结算单失败, supplierId:" + settleOrder.getSupplierId()
                    + ", settleDate:" + settleOrder.getSettleDate(), e);
        }
    }

    /**
     * 结算一组并打款
     *
     * <p>单笔失败不影响其它组; 结算单保持未结算态, 下次 job 或人工重跑可重试
     * (重复结算由 {@code settleSettleRecord} 的 settled CAS 与单头状态双重挡住)。</p>
     *
     * @param settleOrder 该组任一代表行
     */
    private void settleOne(SettleOrder settleOrder) {
        SettleEnum.Scene scene = SettleEnum.Scene.REVERSE.codeEquals(settleOrder.getSettleScene())
                ? SettleEnum.Scene.REVERSE : SettleEnum.Scene.FORWARD;
        SettleRecordDTO record = settleRepository.settleRecordBySupplierAndDate(settleOrder.getSupplierId(),
                settleOrder.getSettleDate(), scene.recordType());
        if (record == null || record.getId() == null) {
            log.warn("到期订单未找到对应结算单, supplierId={}, settleDate={}",
                    settleOrder.getSupplierId(), settleOrder.getSettleDate());
            return;
        }
        // 时刻门禁: 结算单未结算时其 settle_time 是"计划结算时刻", 未到点留给下一轮
        LocalDateTime planSettleTime = record.getSettleTime();
        if (planSettleTime != null && planSettleTime.isAfter(LocalDateTime.now())) {
            log.info("未到计划结算时刻, 本轮跳过: settleRecordId={}, planSettleTime={}", record.getId(), planSettleTime);
            return;
        }
        try {
            ExecuteSettleRes res = settleDomain.settleSettleRecord(record.getId());
            Money settleMoney = res.getSettleMoneyTotal();
            if (settleMoney == null || settleMoney.isNull() || Objects.equals(settleMoney.getCent(), 0L)) {
                return;
            }
            log.info("开始打款:settleRecordId:{}, supplierId:{}, settleMoney:{}",
                    record.getId(), record.getSupplierId(), settleMoney);
            SupplierSettleReq supplierSettleReq = new SupplierSettleReq();
            supplierSettleReq.setAccountId(record.getSupplierId());
            supplierSettleReq.setSettleAmount(settleMoney);
            supplierSettleReq.setJoinSettleOrderNo(res.getSettleRecordCode());
            Money depositAmount = payApi.supplierSettle(supplierSettleReq);
            Money safeDeposit = depositAmount == null ? Money.ZERO : depositAmount;
            // 回写保证金抽成: 结算单 settleMoney 为毛额, 实际到收益账户 = settleMoney - depositAmount
            settleRepository.settleRecordEditDeposit(record.getId(), safeDeposit);
            // 打款成功且保证金回写后才计实际入账, 失败不产生入账事件
            settleDomain.publishSettleDone(record.getId(), record.getSupplierId(), settleMoney, safeDeposit,
                    LocalDateTime.now());
        } catch (Exception e) {
            log.error("结算打款失败, settleRecordId:" + record.getId(), e);
        }
    }
}
