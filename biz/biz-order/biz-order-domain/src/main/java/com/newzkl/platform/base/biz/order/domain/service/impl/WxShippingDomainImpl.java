package com.newzkl.platform.base.biz.order.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.WxShippingApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.config.WxShippingProperties;
import com.newzkl.platform.base.biz.order.domain.service.WxShippingDomain;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.DeliverItemVO;
import com.newzkl.platform.base.biz.order.model.vo.DeliverVO;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrder;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrderQuery;
import com.newzkl.platform.base.biz.order.model.wx.WxShippingResult;
import com.newzkl.platform.base.biz.order.model.wx.WxShippingUploadReq;
import com.newzkl.platform.base.common.core.logistics.LogisticsMethod;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 微信小程序发货信息上报领域服务实现
 *
 * <p>只读编排不落库, 故无事务。需人工处理的情形统一经 {@link #manual} 记带固定前缀的 ERROR 日志,
 * 供日志平台告警; 可重试异常由 port 抛出后原样上抛。</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WxShippingDomainImpl implements WxShippingDomain {

    /**
     * 微信订单状态: 待发货
     */
    private static final int WX_STATE_TO_SHIP = 1;

    /**
     * 微信订单状态: 已发货
     */
    private static final int WX_STATE_SHIPPED = 2;

    /**
     * 统一发货
     */
    private static final int MODE_UNIFIED = 1;

    /**
     * 分拆发货
     */
    private static final int MODE_SPLIT = 2;

    /**
     * 单笔支付单最多包裹数
     */
    private static final int MAX_PACKAGES = 15;

    /**
     * 商品描述最大字数
     */
    private static final int MAX_ITEM_DESC = 120;

    /**
     * 关联不到 sku 时的商品名兜底
     */
    private static final String DEFAULT_ITEM_NAME = "商品";

    private final OrderRepository orderRepository;
    private final AccountApi accountApi;
    private final WxShippingApi wxShippingApi;

    @Override
    public void upload(String orderNo, boolean resend) {
        if (!WxShippingProperties.enabled) {
            log.info("微信发货上报开关关闭, 跳过 orderNo={}", orderNo);
            return;
        }
        OrderQuery query = new OrderQuery();
        query.setOrderNo(orderNo);
        OrderDTO order = orderRepository.order(query);
        if (order == null) {
            manual(orderNo, "订单不存在");
            return;
        }
        if (order.getOrderType() != OrderEnum.OrderType.MEMBER || order.getPayType() != PaymentEnum.PayType.WX) {
            log.debug("非 C 端微信小程序支付订单, 跳过 orderNo={} orderType={} payType={}",
                    orderNo, order.getOrderType(), order.getPayType());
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
            List<WxPaidOrder> shipped = matchByAmount(listPaid(openid, order, WX_STATE_SHIPPED), payCent);
            if (shipped.size() != 1) {
                manual(orderNo, "微信单号匹配失败 hits=" + shipped.size());
                return;
            }
            transactionId = shipped.get(0).getTransactionId();
        } else {
            List<WxPaidOrder> toShip = matchByAmount(listPaid(openid, order, WX_STATE_TO_SHIP), payCent);
            if (toShip.isEmpty()) {
                List<WxPaidOrder> shipped = matchByAmount(listPaid(openid, order, WX_STATE_SHIPPED), payCent);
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
        if (delivers.size() > MAX_PACKAGES) {
            manual(orderNo, "包裹数超 " + MAX_PACKAGES);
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
            if (LogisticsMethod.isShunfeng(wxCompany)) {
                String masked = maskPhone(shipPhone);
                if (masked == null) {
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
            req.setDeliveryMode(MODE_UNIFIED);
        } else {
            req.setDeliveryMode(MODE_SPLIT);
            req.setAllDelivered(Boolean.TRUE);
        }
        if (wxShippingApi.upload(req) == WxShippingResult.MANUAL) {
            manual(orderNo, "微信录入失败");
            return;
        }
        log.info("微信发货上报成功 orderNo={} packages={} resend={}", orderNo, packages.size(), resend);
    }

    private List<WxPaidOrder> listPaid(String openid, OrderDTO order, int wxState) {
        WxPaidOrderQuery query = new WxPaidOrderQuery();
        query.setOpenid(openid);
        query.setPayTimeBegin(order.getPayTime().minusMinutes(WxShippingProperties.payTimeWindowMinutes));
        query.setPayTimeEnd(order.getPayTime().plusMinutes(WxShippingProperties.payTimeWindowMinutes));
        query.setOrderState(wxState);
        return wxShippingApi.listPaidOrders(query);
    }

    private static List<WxPaidOrder> matchByAmount(List<WxPaidOrder> candidates, long payCent) {
        return candidates.stream()
                .filter(it -> it.getPaidAmount() != null && it.getPaidAmount() == payCent)
                .toList();
    }

    private static String itemDesc(List<DeliverItemVO> items, Map<Long, SkuOrderDTO> skuMap) {
        String desc = CollUtil.emptyIfNull(items).stream()
                .map(item -> itemName(skuMap.get(item.getSkuId())) + "*" + item.getCount())
                .collect(Collectors.joining(";"));
        if (StrUtil.isBlank(desc)) {
            desc = DEFAULT_ITEM_NAME;
        }
        return desc.length() <= MAX_ITEM_DESC ? desc : desc.substring(0, MAX_ITEM_DESC - 3) + "...";
    }

    private static String itemName(SkuOrderDTO sku) {
        if (sku == null || sku.getSpuInfo() == null || StrUtil.isBlank(sku.getSpuInfo().getName())) {
            return DEFAULT_ITEM_NAME;
        }
        String attr = sku.getSkuInfo() == null ? null : sku.getSkuInfo().getSaleAttribute();
        return StrUtil.isBlank(attr) ? sku.getSpuInfo().getName() : sku.getSpuInfo().getName() + " " + attr;
    }

    private static String maskPhone(String phone) {
        String trimmed = StrUtil.trim(phone);
        if (StrUtil.isBlank(trimmed) || trimmed.length() < 7) {
            return null;
        }
        return trimmed.substring(0, 3) + "****" + trimmed.substring(trimmed.length() - 4);
    }

    private static void manual(String orderNo, String reason) {
        log.error("[微信发货上报-需人工] orderNo={} reason={}", orderNo, reason);
    }
}
