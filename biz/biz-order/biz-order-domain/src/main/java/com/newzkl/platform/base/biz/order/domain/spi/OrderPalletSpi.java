package com.newzkl.platform.base.biz.order.domain.spi;

import com.newzkl.platform.base.biz.order.model.pallet.*;

import java.util.List;

/**
 * 第三方货盘订单接口
 *
 * <p>用于接入第三方货盘的订单相关功能，如运费计算、订单创建、订单查询等。
 * 不同货盘（如会订货、怡亚通等）实现此接口，通过 Java SPI 机制加载。</p>
 *
 * @author KC
 */
public interface OrderPalletSpi {

    /**
     * 计算运费
     *
     * @param request 运费计算请求
     * @return 运费计算结果
     */
    PalletFreightResult calculateFreight(PalletFreightRequest request);

    /**
     * 创建货盘订单
     *
     * @param request 订单创建请求
     * @return 订单创建结果
     */
    PalletOrderResult createOrder(PalletOrderRequest request);

    /**
     * 查询订单详情
     *
     * @param orderNum 订单号（第三方货盘的订单号）
     * @return 订单详情，如果不存在返回 null
     */
    PalletOrderDetail getOrderDetail(String orderNum);

    /**
     * 查询包裹轨迹
     *
     * @param orderNum 订单号
     * @return 轨迹列表
     */
    List<PalletTrackInfo> queryTrackList(String orderNum);

    /**
     * 获取账户信息
     *
     * @return 账户信息
     */
    PalletAccountInfo getAccountInfo();
}