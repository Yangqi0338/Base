package com.newzkl.platform.base.biz.finance.model.purse.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 小程序虚拟支付充值下单请求
 *
 * <p>充值金额只由后端按 {@code goodsId} 查档位配置得出, 前端不传金额</p>
 *
 * @author noah
 */
@Data
public class VirtualRechargeOrderReq {

    /**
     * 虚拟商品 ID
     *
     * <p>与配置 {@code platform.fi.xpay.goods[].goods-id} 及微信后台虚拟商品一一对应</p>
     */
    @NotNull
    private String goodsId;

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
     * <p>前端生成的充值操作单号, 同一充值意图重复提交落同键, 入账时查重跳过</p>
     */
    @NotNull
    private String bizNo;
}
