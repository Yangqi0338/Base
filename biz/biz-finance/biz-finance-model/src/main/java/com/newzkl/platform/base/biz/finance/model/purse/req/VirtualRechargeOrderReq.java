package com.newzkl.platform.base.biz.finance.model.purse.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 小程序虚拟支付充值下单请求
 *
 * <p>前端传价格匹配配置档位, 实付金额仍以配置档位为准, 前端传值仅作匹配键</p>
 *
 * @author noah
 */
@Data
public class VirtualRechargeOrderReq {

    /**
     * 充值价格, 单位分
     *
     * <p>与配置 {@code platform.fi.xpay.goods[].amount-fen} 一一对应, 匹配不到档位时下单拒绝</p>
     */
    @NotNull
    private Long price;

    /**
     * wx.login 临时凭证
     *
     * <p>后端换取 session_key 生成用户态签名, 用后即弃; 下单时须新取一次</p>
     */
    @NotNull
    private String jsCode;

    /**
     * 幂等键
     *
     * <p>前端生成的充值操作单号, 同一充值意图重复提交落同键, 供发货通知核验回执携带</p>
     */
    @NotNull
    private String bizNo;
}
