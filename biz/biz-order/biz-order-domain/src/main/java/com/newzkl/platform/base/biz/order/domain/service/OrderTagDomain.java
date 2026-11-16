package com.newzkl.platform.base.biz.order.domain.service;

import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 订单商品标签事实采集
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderTagDomain {
    private final GoodsTagApi api;

    /**
     * 为正式创建订单采集完整标签
     * @param order 正式待保存的订单
     */
    public void capture(OrderRes order) {
        List<OrderSpuInfo> copies = new ArrayList<>();
        if (order.getSpuInfoList() != null) {
            copies.addAll(order.getSpuInfoList());
        }
        if (order.getSkuOrderList() != null) {
            order.getSkuOrderList().forEach(sku -> copies.add(sku.getSpuInfo()));
        }
        copies.removeIf(Objects::isNull);
        List<Long> ids = copies.stream().map(OrderSpuInfo::numericId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, List<DisplayTagVO>> tags;
        try {
            tags = api.capture(ids).stream().collect(Collectors.toMap(SpuTagsVO::spuId, SpuTagsVO::tags));
        } catch (RuntimeException exception) {
            log.error("订单标签采集失败 orderNo={} spuIds={}", order.getOrderNo(), ids, exception);
            tags = Map.of();
        }
        for (OrderSpuInfo info : copies) {
            Long spuId = info.numericId();
            info.setTags(spuId == null ? List.of() : tags.getOrDefault(spuId, List.of()));
        }
    }
}
