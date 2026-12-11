package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 客户退款返回 (facade 自带 model, 防腐)。
 *
 * @author KC
 */
@Data
public class MemberRefundRes implements Serializable {

    /**
     * 退款警告信息
     */
    private String refundWarnMsg;

    /**
     * 退款单号
     */
    private String refundNo;

    /**
     * 三方退款单号
     */
    private String thirdTradeNo;

    /**
     * 三方退款状态
     *
     * <p>汇付退款受理结果: S 成功 / P 处理中(需查询退款结果) / F 失败, 为空按成功兼容</p>
     */
    private HuifuEnum.HuiFuResState refundState;
}
