package com.newzkl.platform.base.biz.goods.domain.spi;

import com.newzkl.platform.base.biz.goods.model.pallet.*;

import java.util.List;

/**
 * 第三方货盘商品接口
 *
 * <p>用于接入第三方货盘的商品相关功能，如商品查询、类目管理、品牌管理等。
 * 不同货盘（如会订货、怡亚通等）实现此接口，通过 Java SPI 机制加载。</p>
 *
 * @author KC
 */
public interface GoodsPalletApi {

    /**
     * 根据商品ID获取商品信息
     *
     * @param productId 商品ID（第三方货盘的商品ID）
     * @return 商品详情，如果不存在返回 null
     */
    PalletProductDetail getProductById(String productId);

    /**
     * 批量获取商品信息
     *
     * @param productIds 商品ID列表
     * @return 商品详情列表，不包含不存在的商品
     */
    List<PalletProductDetail> batchGetProducts(List<String> productIds);

    /**
     * 获取类目列表
     *
     * @return 类目列表
     */
    List<PalletCategory> getCategoryList();

    /**
     * 获取品牌列表（分页）
     *
     * @param page 页码，从1开始
     * @param limit 每页数量
     * @return 品牌列表
     */
    List<PalletBrand> getBrandList(int page, int limit);

    /**
     * 根据品牌ID获取品牌信息
     *
     * @param brandIds 品牌ID列表
     * @return 品牌列表
     */
    List<PalletBrand> getBrands(List<String> brandIds);

    /**
     * 获取渠道类型列表
     *
     * @return 渠道类型列表
     */
    List<PalletChannelType> getChannelTypeList();

    /**
     * 获取省份地区列表
     *
     * @return 地区列表
     */
    List<PalletAreaAddress> getAreaAddressList();
}