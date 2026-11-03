package com.newzkl.platform.base.biz.order.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单结算节点入参
 *
 * <p>订单节点调用: 先 upsert {@code settle_order}(+item), 再按归属日期 appendSettlement
 * 把金额追加到对应日期的结算单 (同一节点重复调用幂等)。</p>
 *
 * @author KC
 */
@Data
public class SettleOrderNodeCommand {

    /**
     * 交易单号
     */
    @NotBlank
    private String orderNo;
    /**
     * 供应商ID
     */
    @NotNull
    private Long supplierId;
    /**
     * 触发节点
     */
    @NotNull
    private SettleEnum.Node node;
    /**
     * 节点业务时间 (到期日由此推算)
     */
    private LocalDateTime nodeTime;
    /**
     * 结算类型快照 (可空: 空则读订单/供应商配置兜底)
     */
    private SettleEnum.Type settleType;
    /**
     * 本次节点产生的明细 (下单/支付节点可为空)
     */
    @NotEmpty
    private List<SettleOrderItemCommand> items;
    /**
     * 备注 (取消原因等)
     */
    private String remark;
}
