package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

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
     * 结算金额
     * @ext 单位=分(Money 原生单位, 无损); 订阅方按需换算为元/万元
     */
    private Long settleCent;
    /**
     * 业务真实发生时间(结算单生成时刻)
     */
    private LocalDateTime occurredAt;
}
