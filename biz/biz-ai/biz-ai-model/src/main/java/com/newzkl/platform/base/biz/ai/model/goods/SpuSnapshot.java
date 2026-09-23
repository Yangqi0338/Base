package com.newzkl.platform.base.biz.ai.model.goods;

import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;

/**
 * 商品快照（跨域取数映射后的本域结果，代表一份平台商品的当前状态）
 *
 * <p>索引源文档与实时在架标记来自同一次取数，索引重建与在架判定共用，
 * 同一批商品不再为两种用途各取一次</p>
 *
 * @param onShelf     是否在架（仓库中 / 在售，平台下架与供应商下架视为非在架）
 * @param indexSource 索引源文档，供向量索引装配
 * @author Reach
 */
public record SpuSnapshot(boolean onShelf, SpuPostDocument indexSource) {
}
