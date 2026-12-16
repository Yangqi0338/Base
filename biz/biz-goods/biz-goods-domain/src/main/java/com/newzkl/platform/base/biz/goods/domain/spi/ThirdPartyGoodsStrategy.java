package com.newzkl.platform.base.biz.goods.domain.spi;

import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletAreaAddress;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategory;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletChannelType;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletSpuQuery;
import com.newzkl.platform.base.common.core.model.res.PlatformTreeNode;
import com.newzkl.platform.base.common.ddd.domain.StrategyNullableProcessor;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyGoodsResult;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;

import java.io.Serializable;
import java.util.List;

/**
 * 同一直接供货平台的货盘查询与商品同步
 */
public interface ThirdPartyGoodsStrategy extends StrategyNullableProcessor {

    /**
     * 查询货盘商品分页，保留直接上游的商品展示结构
     *
     * @param query 货盘筛选条件
     * @return 商品分页
     */
    Page<? extends Serializable> palletSpuPage(PalletSpuQuery query);

    /**
     * 查询货盘商品详情
     *
     * @param query 含外部商品 ID 的查询条件
     * @return 对应平台的商品详情，未命中时为空
     */
    Serializable palletSpu(PalletSpuQuery query);

    /**
     * 查询货盘分类树
     *
     * @param query 分类筛选条件
     * @return 对应平台的分类树
     */
    List<? extends PlatformTreeNode<?>> palletCategoryList(PalletCategoryQuery query);

    /**
     * 向直接上游登记选品，无需远程登记的平台默认跳过
     *
     * @param outSpuId 直接上游的商品 ID
     */
    default void selectProduct(String outSpuId) {
    }

    /** 建品前解析本地分类、品牌和运费模板。其他平台默认沿用原有绑定。 */
    default void bindLocalReferences(SpuDTO local) {
    }

    /**
     * 根据商品ID获取商品同步快照
     *
     * @param productId 商品ID（第三方货盘的商品ID）
     * @return 商品同步快照，不存在或查询失败返回 null
     */
    ThirdPartyGoodsSnapshotDTO getProductById(String productId);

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

    /**
     * 同步一个第三方商品
     *
     * <p>biz-goods 不识别各三方的商品结构 只传 platformType + 外部SPU + 商品数据 JSON
     * 由命中的策略(supports(platformType))自行反序列化落库</p>
     *
     * @param platformType 平台类型
     * @param outSpuId     外部商品(SPU)ID
     * @param itemJson     第三方推送的商品数据 JSON
     * @return 同步结果适配
     */
    ThirdPartyGoodsResult sync(ThirdPartyOrderEnum.PlatformTypeEnum platformType, String outSpuId, String itemJson);
}
