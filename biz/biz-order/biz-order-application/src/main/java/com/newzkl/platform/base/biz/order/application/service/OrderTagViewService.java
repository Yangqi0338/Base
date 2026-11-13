package com.newzkl.platform.base.biz.order.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单标签响应投影
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OrderTagViewService {
    private final GoodsTagApi api;

    /**
     * 生成独立的授权订单响应
     * @param order 内部完整订单
     * @param identity 当前可信身份
     * @return 不修改内部事实的响应副本
     */
    public OrderRes view(OrderRes order, AccountEnum.Identity identity) {
        if (order == null) {
            return null;
        }
        List<OrderSpuInfo> originals = new ArrayList<>();
        if (order.getSpuInfoList() != null) {
            originals.addAll(order.getSpuInfoList());
        }
        if (order.getSkuOrderList() != null) {
            order.getSkuOrderList().forEach(sku -> originals.add(sku.getSpuInfo()));
        }
        Map<Long, OrderSpuInfo> bySpu = new LinkedHashMap<>();
        originals.stream().filter(Objects::nonNull).forEach(info -> {
            Long spuId = info.numericId();
            if (spuId != null) {
                bySpu.putIfAbsent(spuId, info);
            }
        });
        List<SpuTagsVO> snapshots = bySpu.entrySet().stream().map(entry -> {
            OrderSpuInfo info = entry.getValue();
            return new SpuTagsVO(entry.getKey(),
                    info.getTags() == null ? List.of() : info.getTags());
        }).toList();
        Map<Long, List<DisplayTagVO>> visible = Map.of();
        if (!snapshots.isEmpty()) {
            try {
                visible = api.historical(snapshots, identity).stream()
                        .collect(Collectors.toMap(SpuTagsVO::spuId, SpuTagsVO::tags));
            } catch (RuntimeException exception) {
                log.error("订单标签授权投影失败 orderNo={}", order.getOrderNo(), exception);
            }
        }
        OrderRes copy = TransferUtils.transfer(order, OrderRes.class);
        Map<Long, List<DisplayTagVO>> result = visible;
        if (order.getSpuInfoList() != null) {
            copy.setSpuInfoList(order.getSpuInfoList().stream().map(info -> copyInfo(info, result)).toList());
        }
        if (order.getSkuOrderList() != null) {
            copy.setSkuOrderList(order.getSkuOrderList().stream().map(sku -> {
                SkuOrderVO copiedSku = TransferUtils.transfer(sku, SkuOrderVO.class);
                copiedSku.setSpuInfo(copyInfo(sku.getSpuInfo(), result));
                return copiedSku;
            }).toList());
        }
        return copy;
    }

    /**
     * 以当前请求身份生成订单视图
     * @param order 内部订单
     * @return 授权副本
     */
    public OrderRes view(OrderRes order) {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (identity != null && SecurityUtils.getClientOrNull() == AccountEnum.Client.USER) {
            identity = AccountEnum.Identity.MEMBER;
        }
        return view(order, identity);
    }

    /**
     * 生成预下单结果副本
     * @param created 可能来自缓存的完整结果
     * @return 授权响应
     */
    public OrderCreateRes view(OrderCreateRes created) {
        if (created == null) {
            return null;
        }
        OrderCreateRes copy = TransferUtils.transfer(created, OrderCreateRes.class);
        copy.setOrderAgg(view(created.getOrderAgg()));
        return copy;
    }

    /**
     * 生成订单分页副本
     * @param page 内部分页
     * @return 授权分页
     */
    public Page<OrderRes> view(
            Page<OrderRes> page) {
        return TransferUtils.transferPage(page, this::view);
    }

    private static OrderSpuInfo copyInfo(OrderSpuInfo info, Map<Long, List<DisplayTagVO>> visible) {
        if (info == null) {
            return null;
        }
        OrderSpuInfo copy = TransferUtils.transfer(info, OrderSpuInfo.class);
        Long spuId = info.numericId();
        copy.setTags(spuId == null ? List.of() : visible.getOrDefault(spuId, List.of()));
        return copy;
    }
}
