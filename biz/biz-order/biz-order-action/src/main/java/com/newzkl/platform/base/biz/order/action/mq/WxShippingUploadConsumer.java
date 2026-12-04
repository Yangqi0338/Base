package com.newzkl.platform.base.biz.order.action.mq;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.DesensitizedUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.WxShippingApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.event.OrderWxShippingUploadEvent;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.DeliverItemVO;
import com.newzkl.platform.base.biz.order.model.vo.DeliverVO;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrder;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrderQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.wechat.WxEnum;
import com.newzkl.platform.base.common.core.wechat.WxMethod;
import com.newzkl.platform.base.biz.order.model.wx.WxShippingUploadReq;
import com.newzkl.platform.base.common.core.logistics.LogisticsMethod;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.wechat.WxProperties;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 微信小程序发货信息上报消费者
 *
 * <p>整单发货完成 / 已发货改物流时触发。可重试异常（网络 / 微信繁忙）上抛由 MQ 重投；
 * 需人工处理的情形记 ERROR 日志后正常返回，不重投。</p>
 *
 * @author KC
 */
@Slf4j
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.ORDER_WX_SHIPPING_UPLOAD_MESSAGE, tag = MQ.Tag.ORDER_WX_SHIPPING_UPLOAD)
public class WxShippingUploadConsumer extends AbstractMessageMQPushConsumer<OrderWxShippingUploadEvent> {

    private final OrderRepository orderRepository;
    private final AccountApi accountApi;
    private final WxShippingApi wxShippingApi;

    @Override
    public void remoteProcess(OrderWxShippingUploadEvent event, Map<String, Object> extMap) {
        upload(event.getOrderNo(), event.isResend());
    }

    // ─────────────────────────────────────────────────────────────────────────

    private void upload(String orderNo, boolean resend) {
        if (!WxProperties.shippingEnabled) {
            log.info("微信发货上报开关关闭, 跳过 orderNo={}", orderNo);
            return;
        }
        OrderQuery query = new OrderQuery();
        query.setOrderNo(orderNo);
        query.setOrderType(OrderEnum.OrderType.MEMBER);
        OrderDTO order = orderRepository.order(query);
        if (order == null) {
            manual(orderNo, "订单不存在");
            return;
        }
        String openid = accountApi.queryWxOpenId(order.getMemberId());
        if (StrUtil.isBlank(openid)) {
            manual(orderNo, "openid 为空");
            return;
        }
        long payCent = order.getAmount().getPayAmount().getCent();
        String transactionId;
        if (resend) {
            List<WxPaidOrder> shipped = matchByAmount(listPaid(openid, order, WxEnum.OrderState.SHIPPED.getCode()), payCent);
            if (shipped.size() != 1) {
                manual(orderNo, "微信单号匹配失败 hits=" + shipped.size());
                return;
            }
            transactionId = shipped.get(0).getTransactionId();
        } else {
            List<WxPaidOrder> toShip = matchByAmount(listPaid(openid, order, WxEnum.OrderState.TO_SHIP.getCode()), payCent);
            if (toShip.isEmpty()) {
                List<WxPaidOrder> shipped = matchByAmount(listPaid(openid, order, WxEnum.OrderState.SHIPPED.getCode()), payCent);
                if (shipped.size() == 1) {
                    log.info("微信侧已发货, 视为已上报 orderNo={}", orderNo);
                    return;
                }
                manual(orderNo, "微信单号匹配失败 hits=0");
                return;
            }
            if (toShip.size() > 1) {
                manual(orderNo, "微信单号匹配失败 hits=" + toShip.size());
                return;
            }
            transactionId = toShip.get(0).getTransactionId();
        }

        List<DeliverVO> delivers = orderRepository.deliverListByOrderNo(orderNo);
        if (CollUtil.isEmpty(delivers)) {
            manual(orderNo, "无发货单");
            return;
        }
        if (delivers.size() > WxMethod.MAX_SHIPPING_PACKAGES) {
            manual(orderNo, "包裹数超 " + WxMethod.MAX_SHIPPING_PACKAGES);
            return;
        }
        Map<Long, SkuOrderDTO> skuMap = orderRepository.skuOrderListByOrderNos(List.of(orderNo)).stream()
                .collect(Collectors.toMap(SkuOrderDTO::getSkuId, Function.identity(), (a, b) -> a));
        String shipPhone = order.getShipVO() == null ? null : order.getShipVO().getShipPhone();

        List<WxShippingUploadReq.Package> packages = new ArrayList<>();
        for (DeliverVO deliver : delivers) {
            String wxCompany = LogisticsMethod.wxDeliveryId(deliver.getExpressCompanyName());
            if (StrUtil.isBlank(wxCompany)) {
                manual(orderNo, "快递公司无微信运力映射: " + deliver.getExpressCompanyName());
                return;
            }
            WxShippingUploadReq.Package pkg = new WxShippingUploadReq.Package();
            pkg.setTrackingNo(deliver.getExpressNo());
            pkg.setExpressCompany(wxCompany);
            pkg.setItemDesc(itemDesc(deliver.getItem(), skuMap));
            if (WxProperties.sfDeliveryId.equals(wxCompany)) {
                String masked = DesensitizedUtil.mobilePhone(shipPhone);
                if (StrUtil.isBlank(masked)) {
                    manual(orderNo, "顺丰缺收件人手机号");
                    return;
                }
                pkg.setReceiverContact(masked);
            }
            packages.add(pkg);
        }

        WxShippingUploadReq req = new WxShippingUploadReq();
        req.setTransactionId(transactionId);
        req.setOpenid(openid);
        req.setPackages(packages);
        if (packages.size() == 1) {
            req.setDeliveryMode(WxEnum.DeliveryMode.UNIFIED.getCode());
        } else {
            req.setDeliveryMode(WxEnum.DeliveryMode.SPLIT.getCode());
            req.setAllDelivered(Boolean.TRUE);
        }
        if (wxShippingApi.upload(req) == WxEnum.ShippingResult.MANUAL) {
            manual(orderNo, "微信录入失败");
            return;
        }
        log.info("微信发货上报成功 orderNo={} packages={} resend={}", orderNo, packages.size(), resend);
    }

    private List<WxPaidOrder> listPaid(String openid, OrderDTO order, int wxState) {
        WxPaidOrderQuery q = new WxPaidOrderQuery();
        q.setOpenid(openid);
        q.setPayTimeBegin(order.getPayTime().minusMinutes(WxProperties.payTimeWindowMinutes));
        q.setPayTimeEnd(order.getPayTime().plusMinutes(WxProperties.payTimeWindowMinutes));
        q.setOrderState(wxState);
        return wxShippingApi.listPaidOrders(q);
    }

    private static List<WxPaidOrder> matchByAmount(List<WxPaidOrder> candidates, long payCent) {
        return candidates.stream()
                .filter(it -> it.getPaidAmount() != null && it.getPaidAmount().equals(payCent))
                .toList();
    }

    private static String itemDesc(List<DeliverItemVO> items, Map<Long, SkuOrderDTO> skuMap) {
        String desc = CollUtil.emptyIfNull(items).stream()
                .map(item -> itemName(skuMap.get(item.getSkuId())) + "*" + item.getCount())
                .collect(Collectors.joining(";"));
        if (StrUtil.isBlank(desc)) {
            desc = WxProperties.defaultItemName;
        }
        return desc.length() <= WxMethod.MAX_ITEM_DESC_LENGTH ? desc
                : desc.substring(0, WxMethod.MAX_ITEM_DESC_LENGTH - 3) + "...";
    }

    private static String itemName(SkuOrderDTO sku) {
        if (sku == null || sku.getSpuInfo() == null || StrUtil.isBlank(sku.getSpuInfo().getName())) {
            return WxProperties.defaultItemName;
        }
        String attr = sku.getSkuInfo() == null ? null : sku.getSkuInfo().getSaleAttribute();
        return StrUtil.isBlank(attr) ? sku.getSpuInfo().getName() : sku.getSpuInfo().getName() + " " + attr;
    }

    private static void manual(String orderNo, String reason) {
        log.error("[微信发货上报-需人工] orderNo={} reason={}", orderNo, reason);
    }
}
