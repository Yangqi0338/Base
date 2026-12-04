package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.order.domain.adapt.api.WxShippingApi;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.wechat.WxMethod;
import com.newzkl.platform.base.common.core.wechat.WxProperties;
import com.newzkl.platform.base.common.core.wechat.req.WxOrderListReq;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrder;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrderQuery;
import com.newzkl.platform.base.common.core.wechat.WxEnum;
import com.newzkl.platform.base.biz.order.model.wx.WxShippingUploadReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 微信小程序发货信息管理端口实现
 *
 * <p>负责 port 模型 ↔ 微信报文转换与 errcode 分流; HTTP 与 token 由 {@link WxMethod} 负责。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WxShippingApiImpl implements WxShippingApi {

    /**
     * 业务时区
     */
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");


    @Override
    public List<WxPaidOrder> listPaidOrders(WxPaidOrderQuery query) {
        List<WxPaidOrder> result = new ArrayList<>();
        String lastIndex = null;
        for (int page = 0; page < WxMethod.MAX_ORDER_LIST_PAGES; page++) {
            WxOrderListReq req = new WxOrderListReq(
                    query.getOpenid(),
                    new WxOrderListReq.PayTimeRange(
                            query.getPayTimeBegin().atZone(ZONE).toEpochSecond(),
                            query.getPayTimeEnd().atZone(ZONE).toEpochSecond()),
                    query.getOrderState(),
                    WxProperties.orderListPageSize,
                    lastIndex);
            JSONObject json = WxMethod.getOrderList(req);
            int errcode = json.getInt("errcode", 0);
            if (errcode != 0) {
                log.warn("get_order_list 失败 errcode={}, errmsg={}", errcode, json.getStr("errmsg"));
                ThrowsException.exception(BaseErrorCode.REMOTE, "微信订单查询失败: " + errcode);
            }
            result.addAll(parsePaidOrders(json));
            if (!json.getBool("has_more", false)) {
                break;
            }
            lastIndex = json.getStr("last_index");
        }
        return result;
    }

    @Override
    public WxEnum.ShippingResult upload(WxShippingUploadReq req) {
        return toResult(WxMethod.uploadShippingInfo(
                uploadBody(req, OffsetDateTime.now(ZONE).truncatedTo(ChronoUnit.MILLIS))));
    }

    /**
     * 组装 upload_shipping_info 请求体
     *
     * @param req        录入请求
     * @param uploadTime 上传时间
     * @return 请求体
     */
    static JSONObject uploadBody(WxShippingUploadReq req, OffsetDateTime uploadTime) {
        JSONArray shippingList = new JSONArray();
        for (WxShippingUploadReq.Package pkg : req.getPackages()) {
            JSONObject item = new JSONObject()
                    .set("tracking_no", pkg.getTrackingNo())
                    .set("express_company", pkg.getExpressCompany())
                    .set("item_desc", pkg.getItemDesc());
            if (pkg.getReceiverContact() != null) {
                item.set("contact", new JSONObject().set("receiver_contact", pkg.getReceiverContact()));
            }
            shippingList.add(item);
        }
        JSONObject body = new JSONObject()
                .set("order_key", new JSONObject()
                        .set("order_number_type", WxEnum.OrderNumberType.TRANSACTION.getCode())
                        .set("transaction_id", req.getTransactionId()))
                .set("logistics_type", WxEnum.LogisticsType.EXPRESS.getCode())
                .set("delivery_mode", req.getDeliveryMode())
                .set("shipping_list", shippingList)
                .set("upload_time", uploadTime.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
                .set("payer", new JSONObject().set("openid", req.getOpenid()));
        if (req.getAllDelivered() != null) {
            body.set("is_all_delivered", req.getAllDelivered());
        }
        return body;
    }

    /**
     * errcode 分流
     *
     * @param json 微信响应
     * @return 录入结果; 系统繁忙抛异常交上游重试
     */
    static WxEnum.ShippingResult toResult(JSONObject json) {
        int errcode = json.getInt("errcode", 0);
        if (errcode == 0) {
            return WxEnum.ShippingResult.SUCCESS;
        }
        if (errcode == WxProperties.ERRCODE_ALREADY_SHIPPED) {
            log.info("微信支付单已发货, 按幂等成功处理");
            return WxEnum.ShippingResult.SUCCESS;
        }
        if (errcode == WxProperties.ERRCODE_SYSTEM_BUSY) {
            ThrowsException.exception(BaseErrorCode.REMOTE, "微信系统繁忙");
        }
        log.error("upload_shipping_info 失败 errcode={}, errmsg={}", errcode, json.getStr("errmsg"));
        return WxEnum.ShippingResult.MANUAL;
    }

    /**
     * 解析 get_order_list 返回项
     *
     * @param json 微信响应
     * @return 支付单列表
     */
    static List<WxPaidOrder> parsePaidOrders(JSONObject json) {
        JSONArray list = json.getJSONArray("order_list");
        if (list == null) {
            return List.of();
        }
        List<WxPaidOrder> result = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            JSONObject it = list.getJSONObject(i);
            WxPaidOrder order = new WxPaidOrder();
            order.setTransactionId(it.getStr("transaction_id"));
            order.setPaidAmount(it.getLong("paid_amount"));
            order.setOrderState(it.getInt("order_state"));
            result.add(order);
        }
        return result;
    }
}
