package com.newzkl.platform.base.biz.store.domain.storeGoods;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StateNotifyDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreGoodsUpdateAggReq;
import com.newzkl.platform.base.biz.store.model.req.GoodsStateAlterReq;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.*;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;

import java.util.List;
import java.util.Map;

/**
 * @author niu
 * @description: 铺货服务
 * @date 2024/4/2 11:09
 */
public interface StoreGoodsDomain {

    /**
     * 上下架通知
     */
    void upDownEvent(SpuEnum.State enable, List<Long> spuIdList);

    /**
     * 按支付成功订单商品行累加店铺行销量
     *
     * <p>按 (storeId, spuId) 聚合有效商品数量, 只增不减; 退款不处理</p>
     *
     * @param skuOrderList 订单商品行
     */
    void increaseSellNum(List<SkuOrderMessageVO> skuOrderList);

    /**
     * 按渠道商汇总 SPU 销量
     *
     * @param channelId 渠道商账号ID
     * @param spuIds    SPU 主键集合
     * @return spuId → 店铺行销量合计; 入参为空返回空 Map
     */
    Map<Long, Integer> channelSpuSellNum(Long channelId, List<Long> spuIds);

    /**
     * 按 SPU 主数据刷新门店铺货快照
     *
     * <p>同步名称、图片、标题、发货时效、分类、建议零售价与供货价; 不动门店售价、状态、销量与上架时间。
     * 规格新增后缺失的 SKU 补 {@code PENDING_LISTING} 行, 售价留空由门店定价; 已删除 SKU 的存量行不删除</p>
     *
     * @param spuId SPU 主键
     * @return 刷新或补建的铺货行数
     */
    int refreshSnapshot(Long spuId);

    /**
     * 商品信息变更联动下架
     *
     * <p>把该商品下所有已上架铺货行置为 {@code UNLISTED + 商品信息变更下架}；
     * 非已上架行保持原状。仅实际命中行时返还商品位并把收藏置失效，重复调用幂等。</p>
     *
     * @param spuId SPU 主键
     */
    void downByGoodsChange(Long spuId);

    /**
     * SPU和SKU聚合商品修改
     */
    StateNotifyDTO updateAgg(StoreGoodsUpdateAggReq req);

    /**
     * 查询铺货列表-渠道商
     */
    Page<StoreGoodsRes> queryDistributions(StoreGoodsQuery query);

    /**
     * 铺货
     */
    void goodsDistribution(Long channelId, Long goodsId);

    /**
     * 无视渠道商选品范围铺货(样式发布专用)
     *
     * <p>商品主数据不存在时跳过, 不抛选品无效异常</p>
     *
     * @param channelId 渠道商账号ID
     * @param spuId     SPU主键
     */
    void goodsDistributionIgnoreScope(Long channelId, Long spuId);

    /**
     * 创建或刷新待上架的零利润采购凭证
     *
     * @param channelId     渠道商账号 ID
     * @param spuId         SPU 主键
     * @param purchasePrice 授权商品的平台采购价，自有商品传 null，按各行渠道销售价计价
     */
    void goodsDistributionZeroProfit(Long channelId, Long spuId, Money purchasePrice);

    /**
     * 按规格创建或刷新零利润采购凭证
     *
     * @param channelId 渠道商账号 ID
     * @param spuId SPU 主键
     * @param purchasePrice 授权商品父行价，未传时取待铺 SKU 最低价
     * @param skuPurchasePrices 原始 SKU ID 到采购价的映射，为空时使用统一定价
     */
    void goodsDistributionZeroProfit(Long channelId, Long spuId, Money purchasePrice, Map<Long, Money> skuPurchasePrices);

    /** 查询当前渠道自有门店有效的零利润采购凭证对应的原始 SPU。 */
    List<Long> purchaseVoucherSpuIds(Long channelId, List<Long> spuIds);

    /**
     * 按渠道商与铺货记录ID解析商品SPU ID
     *
     * <p>只查该渠道商的商品级铺货行; spuId 为空的历史行以 goodsId 兜底, 结果去重</p>
     *
     * @param channelId    渠道商账号ID
     * @param goodsIdList  铺货记录ID集合
     * @return SPU ID列表, 入参为空返回空列表
     */
    List<Long> querySpuIdsByGoodsIds(Long channelId, List<Long> goodsIdList);

    /**
     * 查询铺货商品信息集合
     */
    List<StoreGoodsDTO> getDistributionDetailList(Long channelId, Long goodsId, boolean isSpu);

    /**
     * 更新商品状态
     */
    void alterGoodsState(GoodsStateAlterReq req);

    /**
     * 删除铺货商品
     */
    void delGoods(Long goodsId);

    /**
     * 批量删除铺货商品
     */
    void batchDelGoods(List<Long> goodsIdList);

    /**
     * 铺货列表随机分页查询
     */
    Page<DistributionRandomVO> randomSelectedGoodsPage(DistributionRandomQuery query);

    /**
     * 获取铺货商品分类
     */
    List<DistributionCategoryVO> getDistributionGoodsCategory(Long storeId);

    /**
     * 推荐商品
     */
    void recommendationGoods(Long id);

    /**
     * 取消推荐商品
     */
    void cancelRecommendationGoods(Long id);

    /**
     * 平台门店上架
     * @param id 铺货ID
     */
    void platformStoreListed(Long id);

    /**
     * 平台门店下架
     * @param id 铺货ID
     */
    void platformStoreUnlisted(Long id);

    /**
     * 查询推荐铺货列表
     */
    List<DistributionGoodsDetailRes> queryRecommendationDistributions();

    /**
     * 查询推荐门店列表（每个门店销量最好的商品，按销量排序返回10个）
     */
    List<DistributionGoodsDetailRes> queryRecommendationStores();

    /**
     * 批量随机查询指定数量的门店下的铺货商品
     */
    List<StoreGoodsRes> queryRandomDistribution(StoreGoodsQuery query);

    /**
     * 查询铺货表数据
     */
    StoreGoodsDTO detail(StoreGoodsQuery query);

    /**
     * 按主键查铺货行 (不存在返回 null)
     */
    StoreGoodsDTO findById(Long id);

    /**
     * 查询门店信息
     */
    List<StoreGoodsDTO> list(StoreGoodsQuery query);

    DistributionGoodsDetailRes getDistributionGoodsDetail(Long accountId, Long goodsId);

    /**
     * 过滤出目标渠道商尚未铺货的商品id子集(SPU 级判重)
     *
     * @param channelId    目标渠道商账号ID
     * @param goodsIdList  候选商品id集合
     * @return 未铺货的商品id子集, 恒非 null
     */
    List<Long> filterNotDistributedGoodsIds(Long channelId, List<Long> goodsIdList);

    List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIdList);

    Long queryGoodsIdById(Long id, Long channelId);

    /**
     * 渠道商取消选品
     *
     * <p>上架态或不含虚拟销量的真实销量 sell_num>0 时拒绝</p>
     *
     * @param goodsId   商品ID
     * @param channelId 渠道商账号ID
     */
    void cancelSelected(Long goodsId, Long channelId);

    /**
     * 样板店商品复制上架
     *
     * @param modelShopChannelId 样板店所属渠道商账号ID
     * @param channelId          目标渠道商账号ID
     * @param spuIdList          SPU ID集合(内部会过滤目标已有铺货)
     * @return 实际新增条数(SPU+SKU 行数)
     */
    int syncModelShopGoods(Long modelShopChannelId, Long channelId, List<Long> spuIdList);

    /**
     * 门店商品关联营销视频
     *
     * <p>一个门店商品只能有一个启用的营销视频；
     * 若已有关联视频，则下架旧视频并关联新视频</p>
     *
     * @param channelId 渠道商ID
     * @param storeGoodsId 门店商品ID
     * @param materialId 素材ID
     * @param videoCategoryId 视频分类ID（可选）
     */
    void bindVideo(Long channelId, Long storeGoodsId, Long materialId, Long videoCategoryId);

}
