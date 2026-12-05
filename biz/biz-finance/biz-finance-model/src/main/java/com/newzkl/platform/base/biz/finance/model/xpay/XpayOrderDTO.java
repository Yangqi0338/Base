package com.newzkl.platform.base.biz.finance.model.xpay;

import lombok.Data;

/**
 * 微信虚拟支付订单查询结果 (/xpay/query_order)
 *
 * @author noah
 */
@Data
public class XpayOrderDTO {

    /**
     * 业务订单号
     */
    private String orderId;

    /**
     * 订单状态
     *
     * @ext 0 初始化 1 创建成功 2 已支付待发货 3 发货中 4 已发货 5 商户扣款完成(退款) 6 已关闭 7 退款失败 8 用户收款完成(退款)
     */
    private Integer status;

    /**
     * 用户支付金额, 单位分
     */
    private Long paidFee;

    /**
     * 环境类型
     *
     * @ext 1 现网, 2 沙箱 (与请求参数 env 的 0/1 定义相反)
     */
    private Integer envType;
}
