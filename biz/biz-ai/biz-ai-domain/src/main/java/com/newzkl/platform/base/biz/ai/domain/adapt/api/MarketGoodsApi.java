package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.goods.ChannelGoodsRecord;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionScope;

import java.util.List;

/**
 * 市场商品能力出站端口（biz-ai 对市场域批量取数的统一依赖）
 *
 * <p>按外部域能力划分而非按上层业务划分：选品回筛与在售铺货记录都由市场域一个端口承载，
 * 选品助手与导购助手共用，不再一个业务一个端口</p>
 *
 * @author KC
 */
public interface MarketGoodsApi {

    /**
     * 按渠道商选品范围回筛候选商品
     *
     * <p>只判定入参这批候选商品，不拉取市场全量可选商品</p>
     *
     * @param channelId 渠道商账号 ID
     * @param candidateSpuIds 候选商品 ID
     * @return 范围标记 + 候选中属于选品范围的商品 ID 子集（全平台时等同入参）
     */
    SelectionScope filterBySelectionScope(Long channelId, List<Long> candidateSpuIds);

    /**
     * 批量查询商品的已上架铺货记录
     *
     * @param spuIds 商品 ID 列表
     * @param limit  返回条数上限
     * @return 铺货记录列表，按商品 ID 升序、同商品内按售价升序；无记录返回空列表
     */
    List<ChannelGoodsRecord> listListedRecords(List<Long> spuIds, Integer limit);
}