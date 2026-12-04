package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrder;
import com.newzkl.platform.base.common.core.wechat.WxEnum;
import com.newzkl.platform.base.biz.order.model.wx.WxShippingUploadReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 微信发货 port 报文组装与错误码分流测试
 *
 * @author KC
 */
@DisplayName("微信发货 port 报文与错误码")
class WxShippingApiImplTest {

    @Test
    @DisplayName("统一发货报文: order_key 用微信支付单号, 不带 is_all_delivered, 非顺丰不带 contact")
    void unifiedBody() {
        WxShippingUploadReq req = req(1, null, pkg("YD100", "YD", "洗发水*2", null));
        JSONObject body = WxShippingApiImpl.uploadBody(req, OffsetDateTime.parse("2026-12-02T10:00:00+08:00"));

        assertEquals(2, body.getJSONObject("order_key").getInt("order_number_type"));
        assertEquals("tx1", body.getJSONObject("order_key").getStr("transaction_id"));
        assertEquals(1, body.getInt("logistics_type"));
        assertEquals(1, body.getInt("delivery_mode"));
        assertFalse(body.containsKey("is_all_delivered"));
        assertEquals("2026-12-02T10:00:00+08:00", body.getStr("upload_time"));
        assertEquals("o1", body.getJSONObject("payer").getStr("openid"));
        JSONObject item = body.getJSONArray("shipping_list").getJSONObject(0);
        assertEquals("YD100", item.getStr("tracking_no"));
        assertEquals("YD", item.getStr("express_company"));
        assertEquals("洗发水*2", item.getStr("item_desc"));
        assertFalse(item.containsKey("contact"));
    }

    @Test
    @DisplayName("分拆发货报文: 带 is_all_delivered; 顺丰带 receiver_contact")
    void splitBodyWithShunfeng() {
        WxShippingUploadReq req = req(2, true,
                pkg("SF1", "SF", "a*1", "138****5678"), pkg("YD2", "YD", "b*1", null));
        JSONObject body = WxShippingApiImpl.uploadBody(req, OffsetDateTime.parse("2026-12-02T10:00:00+08:00"));

        assertEquals(2, body.getInt("delivery_mode"));
        assertTrue(body.getBool("is_all_delivered"));
        JSONArray list = body.getJSONArray("shipping_list");
        assertEquals("138****5678", list.getJSONObject(0).getJSONObject("contact").getStr("receiver_contact"));
        assertFalse(list.getJSONObject(1).containsKey("contact"));
    }

    @Test
    @DisplayName("errcode 分流: 0/10060002 成功, -1 抛异常, 其余转人工")
    void resultMapping() {
        assertEquals(WxEnum.ShippingResult.SUCCESS, WxShippingApiImpl.toResult(JSONUtil.parseObj("{\"errcode\":0}")));
        assertEquals(WxEnum.ShippingResult.SUCCESS, WxShippingApiImpl.toResult(JSONUtil.parseObj("{\"errcode\":10060002}")));
        assertEquals(WxEnum.ShippingResult.MANUAL, WxShippingApiImpl.toResult(JSONUtil.parseObj("{\"errcode\":10060003,\"errmsg\":\"x\"}")));
        assertEquals(WxEnum.ShippingResult.MANUAL, WxShippingApiImpl.toResult(JSONUtil.parseObj("{\"errcode\":10060001}")));
        assertThrows(BusinessException.class, () -> WxShippingApiImpl.toResult(JSONUtil.parseObj("{\"errcode\":-1}")));
    }

    @Test
    @DisplayName("get_order_list 返回项解析")
    void parsePaidOrders() {
        JSONObject json = JSONUtil.parseObj("{\"errcode\":0,\"has_more\":false,\"order_list\":["
                + "{\"transaction_id\":\"tx1\",\"paid_amount\":12900,\"order_state\":1}]}");
        List<WxPaidOrder> list = WxShippingApiImpl.parsePaidOrders(json);
        assertEquals(1, list.size());
        assertEquals("tx1", list.get(0).getTransactionId());
        assertEquals(12900L, list.get(0).getPaidAmount());
        assertEquals(1, list.get(0).getOrderState());
    }

    private static WxShippingUploadReq req(int mode, Boolean all, WxShippingUploadReq.Package... pkgs) {
        WxShippingUploadReq req = new WxShippingUploadReq();
        req.setTransactionId("tx1");
        req.setOpenid("o1");
        req.setDeliveryMode(mode);
        req.setAllDelivered(all);
        req.setPackages(List.of(pkgs));
        return req;
    }

    private static WxShippingUploadReq.Package pkg(String no, String company, String desc, String contact) {
        WxShippingUploadReq.Package p = new WxShippingUploadReq.Package();
        p.setTrackingNo(no);
        p.setExpressCompany(company);
        p.setItemDesc(desc);
        p.setReceiverContact(contact);
        return p;
    }
}
