package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.goods.SpuSnapshot;

import java.util.Collection;
import java.util.List;

/**
 * 商品目录能力出站端口（biz-ai 对商品域批量取数的统一依赖）
 *
 * <p>按外部域能力划分而非按上层业务划分：索引源装配与在架判定由同一份商品快照承载，
 * 商品池分页另由同一端口承载，新增 Agent 业务不再新增端口</p>
 *
 * @author Reach
 */
public interface GoodsCatalogApi {

    /**
     * 按 SPU 主键批量取商品快照
     *
     * <p>同一批商品只取一次，调用方按在架标记自行决定建点或摘点</p>
     *
     * @param spuIds SPU 主键集合
     * @return 商品快照列表，查不到的商品不出现，无匹配返回空列表
     */
    List<SpuSnapshot> listSnapshots(Collection<Long> spuIds);

    /**
     * 游标分页取平台审核通过的商品 ID
     *
     * @param lastSpuId 上一页最后一个商品 ID，首页传 0
     * @param size      单页条数，超过 200 按 200 处理
     * @return 商品 ID 列表，无更多数据返回空列表
     */
    List<Long> pageAuditPassedSpuIds(Long lastSpuId, Integer size);
}
