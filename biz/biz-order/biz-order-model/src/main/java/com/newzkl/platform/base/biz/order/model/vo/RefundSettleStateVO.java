package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.biz.order.model.enums.RefundSettleStateEnum;
import lombok.Data;

/**
 * 退款时点的结算状态
 *
 * <p>售后通过分支据此决定供应商侧动作: 无结算单不动作 / 待结算撤销待结算行 /
 * 已结算按 {@code settleRecordId} 生成次日反向结算单。</p>
 *
 * @author KC
 */
@Data
public class RefundSettleStateVO {

    /**
     * 结算状态: 无结算单 / 待结算 / 已结算
     */
    private RefundSettleStateEnum state;
    /**
     * 已结算时的原结算单 ID (待结算 / 无单时为 null)
     */
    private Long settleRecordId;
    /**
     * 待结算时的待结算行 ID (settle_order_wait.id)
     */
    private Long waitSettleId;
    /**
     * 待结算行的类型 (0 商品 / 1 运费)
     */
    private Integer waitSettleType;
    /**
     * 已存在的反向待结算行 ID; 非空表示该 SKU 已生成过反向单 (幂等提示)
     */
    private Long reverseWaitSettleId;
    /**
     * 是否可直接撤销待结算 (state=WAIT_SETTLE 且待结算行未挂结算单)
     */
    private boolean revocable;
    /**
     * 处理说明 (日志/排障用)
     */
    private String message;
}
