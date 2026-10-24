package com.newzkl.platform.base.biz.finance.model.purse.res;

import com.newzkl.platform.base.biz.finance.model.pay.res.PayBaseRes;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import lombok.Data;

@Data
public class MemberRefundRes implements PayBaseRes {

    /**
     * 退款警告信息
     */
    private String refundWarnMsg;

    /**
     * 退款单号
     */
    private Long refundNo;

    /**
     * 三方退款单号
     */
    private String thirdTradeNo;

    /**
     * 三方退款状态: S 成功 / P 处理中 / F 失败
     */
    private HuifuEnum.HuiFuResState refundState;

}
