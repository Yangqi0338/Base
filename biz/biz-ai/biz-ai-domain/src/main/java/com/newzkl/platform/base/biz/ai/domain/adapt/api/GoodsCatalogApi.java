package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;

import java.util.List;
import java.util.Set;

/**
 * 商品目录能力出站端口（biz-ai 对商品域批量取数的统一依赖）
 *
 * <p>按外部域能力划分而非按上层业务划分：索引源、商品池分页、在架判定都由商品域一个端口承载，
 * 新增 Agent 业务不再新增端口</p>
 *
 * @author Reach
 */
public interface GoodsCatalogApi {

    /**
     * 按 SPU 主键批量取索引源
     *
     * @param spuIds SPU 主键列表
     * @return 索引文档列表，无匹配返回空列表
     */
    List<SpuPostDocument> listIndexSource(List<Long> spuIds);

    /**
     * 游标分页取平台审核通过的商品 ID
     *
     * @param lastSpuId 上一页最后一个商品 ID，首页传 0
     * @param size      单页条数，超过 200 按 200 处理
     * @return 商品 ID 列表，无更多数据返回空列表
     */
    List<Long> pageAuditPassedSpuIds(Long lastSpuId, Integer size);

    /**
     * 从入参中筛出处于在架状态的商品 ID
     *
     * @param spuIds 商品 ID 列表
     * @return 在架商品 ID 集合，非在架与查不到的不出现
     */
    Set<Long> onShelfSpuIds(List<Long> spuIds);
}