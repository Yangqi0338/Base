package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 结算完成事件
 *
 * <p>按供应商生成结算单后投递一条, 语义 = 该供应商本月结算金额 +结算金额,
 * 见 LocalMessageApi#publishSettleDone</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SettleDoneEvent implements Serializable {
    /**
     * 结算单主键
     */
    private Long settleRecordId;
    /**
     * 归属供应商账号
     * @ext 结算单本身即供应商维度, 供订阅方按主体统计而无需反查订单域
     */
    private Long supplierId;
    /**
     * 结算单应结毛额
     */
    private Money settleAmount;
    /**
     * 保证金抽成金额
     * @ext 实际到收益账户金额 = settleAmount - depositAmount
     */
    private Money depositAmount;
    /**
     * 实际入账时间
     */
    private LocalDateTime occurredAt;

    /**
     * 涉及门店id列表
     * @ext 结算行为供应商维度一单跨门店, 由生产端按结算行关联交易单去重得出; 无门店维度订单时为空列表
     */
    private List<Long> storeIds;
}
