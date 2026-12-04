package com.newzkl.platform.base.biz.finance.domain.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.XpayApi;
import com.newzkl.platform.base.biz.finance.model.purse.req.VirtualRechargeOrderReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualPayParamsRes;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverNotifyDTO;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverVerifyRes;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayOrderDTO;
import com.newzkl.platform.base.biz.finance.model.xpay.XpaySessionDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.XpayProperties;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.XpayProperties.GoodsItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * 微信虚拟支付充值领域服务测试
 *
 * <p>覆盖下单参数组装、通知核验 (反查支付状态/金额一致性) 与重复通知幂等</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
class XpayRechargeDomainImplTest {

    @Mock
    private XpayApi xpayApi;

    @InjectMocks
    private XpayRechargeDomainImpl domain;

    /**
     * 静态配置现场保护
     */
    private boolean originEnabled;
    private Integer originEnv;
    private List<GoodsItem> originGoods;
    private String originOfferId;
    private String originAppKey;
    private String originSandboxAppKey;

    @BeforeEach
    void setUp() {
        originEnabled = XpayProperties.enabled;
        originEnv = XpayProperties.env;
        originGoods = XpayProperties.goods;
        originOfferId = XpayProperties.offerId;
        originAppKey = XpayProperties.appKey;
        originSandboxAppKey = XpayProperties.sandboxAppKey;
        XpayProperties.enabled = true;
        XpayProperties.env = 1;
        XpayProperties.offerId = "OFFER-1";
        XpayProperties.appKey = "prod-app-key";
        XpayProperties.sandboxAppKey = "sandbox-app-key";
        XpayProperties.goods = List.of(goodsItem("G_1000", "10元充值包", 1000L));
    }

    @AfterEach
    void tearDown() {
        XpayProperties.enabled = originEnabled;
        XpayProperties.env = originEnv;
        XpayProperties.goods = originGoods;
        XpayProperties.offerId = originOfferId;
        XpayProperties.appKey = originAppKey;
        XpayProperties.sandboxAppKey = originSandboxAppKey;
    }

    @Test
    @DisplayName("下单: signData 组装档位金额, 返回直传参数并存内存充值单")
    void createOrderBuildsSignDataFromConfig() {
        when(xpayApi.session("js-code")).thenReturn(session("o-1"));

        VirtualRechargeOrderReq req = new VirtualRechargeOrderReq();
        req.setGoodsId("G_1000");
        req.setJsCode("js-code");
        req.setBizNo("BIZ-1");

        VirtualPayParamsRes res = domain.createOrder(req, 100L);

        assertNotNull(res.getSignData());
        assertTrue(res.getSignData().contains("\"productId\":\"G_1000\""));
        assertTrue(res.getSignData().contains("\"goodsPrice\":1000"));
        assertTrue(res.getSignData().contains("\"mode\":\"short_series_goods\""));
        assertTrue(res.getSignData().contains("\"env\":1"));
        assertNotEquals("", res.getPaySig());
        assertNotEquals("", res.getSignature());
        assertNotNull(res.getOutTradeNo());
        assertEquals(1, res.getEnv());
    }

    @Test
    @DisplayName("下单: 未开通时拒绝")
    void createOrderRejectsWhenDisabled() {
        XpayProperties.enabled = false;
        VirtualRechargeOrderReq req = new VirtualRechargeOrderReq();
        req.setGoodsId("G_1000");
        req.setJsCode("js-code");
        req.setBizNo("BIZ-1");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain.createOrder(req, 100L));
        assertTrue(ex.getMessage().contains("虚拟支付未开通"));
    }

    @Test
    @DisplayName("下单: 档位不存在时拒绝")
    void createOrderRejectsUnknownGoods() {
        VirtualRechargeOrderReq req = new VirtualRechargeOrderReq();
        req.setGoodsId("G_UNKNOWN");
        req.setJsCode("js-code");
        req.setBizNo("BIZ-1");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain.createOrder(req, 100L));
        assertTrue(ex.getMessage().contains("充值档位不存在"));
    }

    @Test
    @DisplayName("核验: 反查已支付且金额一致, 返回入账信息; 重复通知静默")
    void verifyDeliverPassesPaidOrderThenSilencesDup() {
        String outTradeNo = createPendingOrder();
        when(xpayApi.queryOrder(anyString(), anyInt(), anyString())).thenReturn(wxOrder(2, 1000L));

        XpayDeliverVerifyRes res = domain.verifyDeliver(deliverNotify(outTradeNo, 2, 1000L));

        assertNotNull(res);
        assertEquals(100L, res.getAccountId());
        assertEquals("BIZ-1", res.getBizNo());
        assertEquals(1000L, res.getAmountFen());
        assertEquals(outTradeNo, res.getOutTradeNo());
        domain.markCredited(res.getOutTradeNo());

        // 已标记入账: 同单重复通知静默跳过
        assertNull(domain.verifyDeliver(deliverNotify(outTradeNo, 2, 1000L)));
    }

    @Test
    @DisplayName("核验: 无对应充值单拒绝 (重启丢单兜底路径)")
    void verifyDeliverRejectsMissingOrder() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain.verifyDeliver(deliverNotify("VP_MISSING", 2, 1000L)));
        assertTrue(ex.getMessage().contains("充值单不存在"));
    }

    @Test
    @DisplayName("核验: 反查订单未支付拒绝")
    void verifyDeliverRejectsUnpaidOrder() {
        String outTradeNo = createPendingOrder();
        when(xpayApi.queryOrder(anyString(), anyInt(), anyString())).thenReturn(wxOrder(1, 1000L));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain.verifyDeliver(deliverNotify(outTradeNo, 2, 1000L)));
        assertTrue(ex.getMessage().contains("订单未支付"));
    }

    @Test
    @DisplayName("核验: 反查实付金额与档位不一致拒绝")
    void verifyDeliverRejectsPaidFeeMismatch() {
        String outTradeNo = createPendingOrder();
        when(xpayApi.queryOrder(anyString(), anyInt(), anyString())).thenReturn(wxOrder(2, 500L));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain.verifyDeliver(deliverNotify(outTradeNo, 2, 500L)));
        assertTrue(ex.getMessage().contains("实付金额"));
    }

    @Test
    @DisplayName("核验: 非道具发货事件静默跳过")
    void verifyDeliverSkipsOtherEvents() {
        XpayDeliverNotifyDTO dto = deliverNotify("VP1", 2, 1000L);
        dto.setEvent("xpay_coin_pay_notify");
        assertNull(domain.verifyDeliver(dto));
    }

    /**
     * 先下一单形成内存充值单现场
     *
     * @return 生成的业务订单号
     */
    private String createPendingOrder() {
        when(xpayApi.session(anyString())).thenReturn(session("o-1"));
        VirtualRechargeOrderReq req = new VirtualRechargeOrderReq();
        req.setGoodsId("G_1000");
        req.setJsCode("js-code");
        req.setBizNo("BIZ-1");
        return domain.createOrder(req, 100L).getOutTradeNo();
    }

    /**
     * 发货通知报文
     *
     * @param outTradeNo  业务订单号
     * @param env         环境
     * @param actualPrice 实付价格, 单位分
     */
    private XpayDeliverNotifyDTO deliverNotify(String outTradeNo, int env, long actualPrice) {
        XpayDeliverNotifyDTO dto = new XpayDeliverNotifyDTO();
        dto.setEvent("xpay_goods_deliver_notify");
        dto.setOpenId("o-1");
        dto.setEnv(env);
        dto.setOutTradeNo(outTradeNo);
        XpayDeliverNotifyDTO.GoodsInfo goodsInfo = new XpayDeliverNotifyDTO.GoodsInfo();
        goodsInfo.setProductId("G_1000");
        goodsInfo.setQuantity(1);
        goodsInfo.setActualPrice(actualPrice);
        dto.setGoodsInfo(goodsInfo);
        return dto;
    }

    /**
     * 微信反查订单结果
     */
    private XpayOrderDTO wxOrder(int status, long paidFee) {
        XpayOrderDTO dto = new XpayOrderDTO();
        dto.setStatus(status);
        dto.setPaidFee(paidFee);
        dto.setEnvType(2);
        return dto;
    }

    /**
     * jscode2session 结果
     */
    private XpaySessionDTO session(String openId) {
        XpaySessionDTO dto = new XpaySessionDTO();
        dto.setOpenId(openId);
        dto.setSessionKey("tiiktZGuI2sWbE0S7f7XniA==");
        return dto;
    }

    /**
     * 档位配置项
     */
    private GoodsItem goodsItem(String goodsId, String name, Long amountFen) {
        GoodsItem item = new GoodsItem();
        item.setGoodsId(goodsId);
        item.setName(name);
        item.setAmountFen(amountFen);
        return item;
    }
}
