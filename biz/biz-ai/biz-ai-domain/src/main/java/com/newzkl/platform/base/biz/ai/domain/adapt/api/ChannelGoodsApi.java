package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.goods.ChannelGoodsRecord;

import java.util.List;

/**
 * 渠道商在售铺货记录端口（C 端按渠道商与门店展开商品的数据来源）
 *
 * @author KC
 */
public interface ChannelGoodsApi {

    /**
     * 批量查询商品的已上架铺货记录
     *
     * @param spuIds 商品 ID 列表
     * @param limit  返回条数上限
     * @return 铺货记录列表，按商品 ID 升序、同商品内按售价升序；无记录返回空列表
     */
    List<ChannelGoodsRecord> listListedRecords(List<Long> spuIds, Integer limit);
}