package com.newzkl.platform.base.biz.store.facade;


import com.newzkl.platform.base.biz.store.facade.model.*;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;
import java.util.Map;

public interface StoreGoodsFacade {
    void upDownEvent(UpDownReq event);

    /**
     * 按商品刷新铺货采购价快照
     *
     * @param req 商品主键
     * @return 刷新的铺货行数
     */
    int refreshSnapshot(SpuIdRpcReq req);

    /**
     * 查询渠道商已铺货的商品ID列表 (SPU 级)
     *
     * @param query 渠道商ID
     * @return 已铺货商品ID列表
     */
    List<Long> getDistributedGoodsIdList(DistributedGoodsRpcQuery query);

    /**
     * 按渠道商批量汇总 SPU 销量
     *
     * <p>取该渠道商全部门店 SPU 铺货行的 {@code SUM(sell_num)}, 未命中不落键</p>
     *
     * @param query 渠道商账号ID + SPU 主键集合
     * @return spuId → 销量合计; 入参为空返回空 Map
     */
    Map<Long, Integer> queryChannelSpuSellNum(ChannelGoodsRpcQuery query);

    /**
     * 按铺货记录ID批量查铺货明细 (含 spu/sku 富化字段)
     *
     * @param query 铺货记录ID列表
     * @return 铺货明细列表, 入参为空返回空列表
     */
    List<StoreGoodsDetailRpcVO> listByIdList(StoreGoodsIdsRpcQuery query);

    /**
     * 按渠道商与铺货记录ID批量解析商品SPU ID
     *
     * <p>只查该渠道商的商品级铺货行; spuId 为空的历史行以 goodsId 兜底, 结果去重</p>
     *
     * @param query 渠道商ID与铺货记录ID列表
     * @return SPU ID列表, 入参为空返回空列表
     */
    List<Long> querySpuIdsByGoodsIds(StoreGoodsIdsRpcQuery query);

    /**
     * 按 SKU 查铺货明细 (渠道商 + 门店 + skuId 唯一定位一条 SKU 级铺货)
     *
     * @param query 渠道商ID + 门店ID + skuId
     * @return 铺货明细, 不存在返回 null; 当前仅基础字段 (供 biz-order 再来一单取铺货ID),
     *         spu/sku 富化字段不做, 需要时参照 {@link #listByIdList} 补
     */
    Long selectBySkuId(StoreGoodsSkuRpcQuery query);

    /**
     * 批量查询商品的已上架铺货记录明细（供下游按商品展开在售来源）
     *
     * @param query 商品 ID 列表与返回条数上限 (超过 200 按 200 处理)
     * @return 铺货记录明细，按商品 ID 升序、同商品内按售价升序；无记录返回空列表
     */
    List<ChannelGoodsRecordRpcVO> listListedRecords(ListedRecordRpcQuery query);

    /**
     * 分页查询渠道商在平台渠道商端已选中的 SPU 铺货行
     *
     * @param query 渠道商、筛选与分页条件
     * @return 已选 SPU 分页; 入参渠道商为空时返回空分页
     */
    Page<StoreGoodsDetailRpcVO> pageChannelSelectedSpu(ChannelSelectedSpuRpcQuery query);

    /**
     * 为渠道商加入平台选品
     *
     * @param req 渠道商账号 ID 与 SPU ID 集合
     */
    void selectGoods(StoreGoodsSelectionRpcReq req);

    /**
     * 创建或刷新渠道待上架的零利润采购凭证
     *
     * @param req 渠道商账号、SPU 与授权商品的平台采购价，自有商品不传价格
     */
    void createZeroProfitStoreGoods(StoreGoodsZeroProfitRpcReq req);

    /** 按渠道和原始商品 ID 查询已有零利润采购凭证的 SPU 子集。 */
    List<Long> purchaseVoucherSpuIds(ChannelGoodsRpcQuery query);

    /**
     * 批量查询渠道商选品 SPU 下的 SKU 行。
     *
     * @param query 渠道商账号 ID 和选品 SPU 行 ID 列表
     * @return 选品 SKU 行及其基础字段
     */
    List<StoreGoodsDetailRpcVO> listSkuBySelectedSpuIds(StoreGoodsIdsRpcQuery query);

    /**
     * 按选品 SKU ID 查询当前渠道商的 SKU 行。
     *
     * @param query 渠道商账号 ID 和选品 SKU 行 ID 列表
     * @return 选品 SKU 行及其基础字段
     */
    List<StoreGoodsDetailRpcVO> listSelectedSkuByIds(StoreGoodsIdsRpcQuery query);

    /**
     * 过滤出目标渠道商尚未铺货的商品id子集(SPU 级判重, 供 useStyle 选品先算扣位数量)
     *
     * @param query 目标渠道商账号ID与候选商品id集合
     * @return 未铺货的商品id子集, 恒非 null
     */
    List<Long> filterNotDistributedGoodsIds(ChannelGoodsRpcQuery query);

    /**
     * 样式选品，为目标渠道商补齐指定商品；不受渠道商选品范围限制。
     *
     * @param query 目标渠道商账号ID与SPU ID集合
     */
    void selectStyleGoods(ChannelGoodsRpcQuery query);

    /**
     * 样板店商品复制上架(选品直接上架)
     *
     * @param req 样板店所属渠道商账号ID、目标渠道商账号ID与SPU ID集合(内部会再过滤目标已有铺货)
     * @return 实际新增条数(SPU+SKU 行数)
     */
    int syncModelShopGoods(ModelShopSyncRpcReq req);

    /**
     * 查询渠道商已铺货的商品ID子集 (SPU 级)
     *
     * @param query 渠道商ID与候选商品ID集合
     * @return 已铺货的商品ID子集
     */
    List<Long> queryChannelExistGoodsIds(ChannelGoodsRpcQuery query);

    /**
     * 按铺货记录ID查商品ID
     *
     * @param query 铺货记录ID与渠道商ID
     * @return 商品ID, 不存在返回 null
     */
    Long queryGoodsIdById(StoreGoodsRpcQuery query);

    /**
     * 取消选品 (删除该渠道商该商品的全部 SPU+SKU 铺货记录)
     *
     * @param req 商品ID与渠道商ID
     */
    void cancelSelected(CancelSelectedRpcReq req);


    /** 反查渠道自己的铺货凭证，包含未上架记录。 */
    List<Long> selectedChannelIds(SpuIdRpcReq req);
}
