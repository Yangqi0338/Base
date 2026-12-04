package com.newzkl.platform.base.biz.finance.domain.service.impl;

import cn.hutool.core.lang.Opt;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.XpayApi;
import com.newzkl.platform.base.biz.finance.domain.service.XpayRechargeDomain;
import com.newzkl.platform.base.biz.finance.domain.xpay.XpaySigner;
import com.newzkl.platform.base.biz.finance.model.purse.req.VirtualRechargeOrderReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualGoodsRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualPayParamsRes;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverNotifyDTO;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverVerifyRes;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayOrderDTO;
import com.newzkl.platform.base.biz.finance.model.xpay.XpaySessionDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.XpayProperties;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.XpayProperties.GoodsItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 微信虚拟支付充值领域服务实现
 *
 * <p>充值单存进程内 {@link ConcurrentHashMap} (用户决策: 不落 Redis 不落库),
 * 写入时惰性清理过期单; 重启/发版丢单后, 迟到的发货通知按 bizNo 流水幂等兜底</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class XpayRechargeDomainImpl implements XpayRechargeDomain {

    /**
     * 道具发货通知事件名
     */
    private static final String EVENT_GOODS_DELIVER = "xpay_goods_deliver_notify";

    /**
     * 充值单内存态过期时长, 24h
     */
    private static final long ORDER_TTL_MILLIS = 24 * 60 * 60 * 1000L;

    /**
     * 已支付状态区间下界 (2 已支付待发货)
     */
    private static final int STATUS_PAID_MIN = 2;

    /**
     * 已支付状态区间上界 (4 已发货)
     */
    private static final int STATUS_PAID_MAX = 4;

    /**
     * 虚拟支付出站端口
     */
    private final XpayApi xpayApi;

    /**
     * 内存充值单, key = 业务订单号
     */
    private final Map<String, RechargeOrder> orders = new ConcurrentHashMap<>();

    /**
     * {@inheritDoc}
     */
    @Override
    public List<VirtualGoodsRes> goods() {
        List<VirtualGoodsRes> res = new ArrayList<>();
        for (GoodsItem item : XpayProperties.goods) {
            VirtualGoodsRes goods = new VirtualGoodsRes();
            goods.setGoodsId(item.getGoodsId());
            goods.setName(item.getName());
            goods.setAmount(Money.of(item.getAmountFen()));
            res.add(goods);
        }
        return res;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public VirtualPayParamsRes createOrder(VirtualRechargeOrderReq req, Long accountId) {
        // 开关与档位前置拦截, 充值金额只信配置档位
        ThrowsException.isTrue(!XpayProperties.enabled, BaseErrorCode.PARAM, "虚拟支付未开通");
        int env = Opt.ofNullable(XpayProperties.env).orElse(0);
        String appKey = env == 1 ? XpayProperties.sandboxAppKey : XpayProperties.appKey;
        ThrowsException.isTrue(StrUtil.isBlank(XpayProperties.offerId) || StrUtil.isBlank(appKey),
                BaseErrorCode.PARAM, "虚拟支付配置未填写");
        ThrowsException.isTrue(StrUtil.isBlank(req.getBizNo()), BaseErrorCode.PARAM, "幂等键不能为空");
        ThrowsException.isTrue(accountId == null, BaseErrorCode.PARAM, "当前账号不存在");
        GoodsItem item = XpayProperties.goods(req.getGoodsId());
        ThrowsException.isTrue(item == null, BaseErrorCode.PARAM, "充值档位不存在");
        ThrowsException.isTrue(item.getAmountFen() == null || item.getAmountFen() <= 0,
                BaseErrorCode.PARAM, "充值档位金额未配置");

        // wx.login 临时凭证换 session_key (用后即弃, 不落库)
        XpaySessionDTO session = xpayApi.session(req.getJsCode());
        ThrowsException.isTrue(session == null || StrUtil.isBlank(session.getSessionKey()),
                BaseErrorCode.REMOTE, "微信授权失败: session_key 为空");

        // 生成业务订单号并组装 signData, 签名串与返回给前端的串必须为同一字符串
        String outTradeNo = nextOutTradeNo();
        String signData = JSONUtil.createObj()
                .set("offerId", XpayProperties.offerId)
                .set("buyQuantity", 1)
                .set("env", env)
                .set("currencyType", "CNY")
                .set("mode", "short_series_goods")
                .set("productId", item.getGoodsId())
                .set("goodsPrice", item.getAmountFen())
                .set("outTradeNo", outTradeNo)
                .set("attach", "")
                .toString();
        VirtualPayParamsRes res = new VirtualPayParamsRes();
        res.setSignData(signData);
        res.setPaySig(XpaySigner.paySig(appKey, "requestVirtualPayment", signData));
        res.setSignature(XpaySigner.signature(session.getSessionKey(), signData));
        res.setOutTradeNo(outTradeNo);
        res.setEnv(env);

        // 内存充值单落库 (进程内), 顺带清理过期单
        RechargeOrder order = new RechargeOrder();
        order.outTradeNo = outTradeNo;
        order.bizNo = req.getBizNo();
        order.accountId = accountId;
        order.goodsId = item.getGoodsId();
        order.amountFen = item.getAmountFen();
        order.openId = session.getOpenId();
        order.env = env;
        order.createTime = System.currentTimeMillis();
        orders.put(outTradeNo, order);
        expireOrders();
        return res;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public XpayDeliverVerifyRes verifyDeliver(XpayDeliverNotifyDTO dto) {
        // 非道具发货事件静默跳过 (应答成功, 避免微信重试)
        if (dto == null || !EVENT_GOODS_DELIVER.equals(dto.getEvent())) {
            return null;
        }
        // 空单号或进程重启丢单/通知迟到超 TTL: 依赖后续 bizNo 流水幂等, 此处拒绝让微信重试留痕
        if (StrUtil.isBlank(dto.getOutTradeNo())) {
            log.error("虚拟支付发货通知缺少业务订单号, env={}", dto.getEnv());
            ThrowsException.exception(BaseErrorCode.PARAM, "充值单不存在或已失效");
        }
        RechargeOrder order = orders.get(dto.getOutTradeNo());
        if (order == null) {
            // 进程重启丢单或通知迟到超 TTL: 依赖后续 bizNo 流水幂等, 此处拒绝让微信重试留痕
            log.error("虚拟支付发货通知无对应充值单 outTradeNo={}, env={}", dto.getOutTradeNo(), dto.getEnv());
            ThrowsException.exception(BaseErrorCode.PARAM, "充值单不存在或已失效");
        }
        if (order.credited) {
            // 同单重复通知, 直接应答成功
            return null;
        }

        // 商品一致性校验
        String productId = dto.getGoodsInfo() == null ? null : dto.getGoodsInfo().getProductId();
        ThrowsException.isTrue(!Objects.equals(productId, order.goodsId),
                BaseErrorCode.PARAM, "发货通知商品不一致");

        // 支付真伪与实付金额以服务端反查为准 (通知为无签名明文推送)
        XpayOrderDTO wxOrder = xpayApi.queryOrder(order.openId, order.env, order.outTradeNo);
        ThrowsException.isTrue(wxOrder == null, BaseErrorCode.REMOTE, "虚拟支付订单反查失败");
        ThrowsException.isTrue(wxOrder.getStatus() == null
                        || wxOrder.getStatus() < STATUS_PAID_MIN || wxOrder.getStatus() > STATUS_PAID_MAX,
                BaseErrorCode.REMOTE, "订单未支付: status=" + wxOrder.getStatus());
        ThrowsException.isTrue(!Objects.equals(wxOrder.getPaidFee(), order.amountFen),
                BaseErrorCode.PARAM, "订单实付金额与充值档位不一致");

        XpayDeliverVerifyRes res = new XpayDeliverVerifyRes();
        res.setOutTradeNo(order.outTradeNo);
        res.setBizNo(order.bizNo);
        res.setAccountId(order.accountId);
        res.setAmountFen(order.amountFen);
        return res;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void markCredited(String outTradeNo) {
        orders.computeIfPresent(outTradeNo, (key, order) -> {
            order.credited = true;
            return order;
        });
    }

    /**
     * 生成业务订单号
     *
     * <p>微信要求 8-32 字符, 仅数字/字母/符号 _-|*@, 不能下划线开头;
     * 格式 VP + 毫秒 + 4 位随机数字 = 19 字符</p>
     *
     * @return 业务订单号
     */
    private String nextOutTradeNo() {
        return "VP" + System.currentTimeMillis() + RandomUtil.randomNumbers(4);
    }

    /**
     * 惰性清理过期充值单
     */
    private void expireOrders() {
        long deadline = System.currentTimeMillis() - ORDER_TTL_MILLIS;
        orders.values().removeIf(order -> order.createTime < deadline);
    }

    /**
     * 内存充值单
     */
    private static class RechargeOrder {
        /**
         * 业务订单号
         */
        String outTradeNo;
        /**
         * 充值幂等键
         */
        String bizNo;
        /**
         * 充值目标账号 ID
         */
        Long accountId;
        /**
         * 虚拟商品 ID
         */
        String goodsId;
        /**
         * 充值金额, 单位分
         */
        Long amountFen;
        /**
         * 用户 openid
         */
        String openId;
        /**
         * 环境, 0 现网, 1 沙箱
         */
        int env;
        /**
         * 创建时间, 毫秒
         */
        long createTime;
        /**
         * 是否已入账
         */
        boolean credited;
    }
}
