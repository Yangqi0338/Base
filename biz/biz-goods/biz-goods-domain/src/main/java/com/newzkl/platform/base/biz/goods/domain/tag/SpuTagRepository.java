package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import java.util.List;

/**
 * 商品标签结果持久化端口
 */
public interface SpuTagRepository {
    /**
     * 幂等保存一个标签结果
     * @param tag 当前命中结果
     */
    void upsert(SpuTagDTO tag);
    /**
     * 移除一个标签结果
     * @param spuId 平台商品主键
     * @param code 标签定义
     */
    void remove(Long spuId, SpuTagDefinition code);
    /**
     * 批量取得当前结果
     * @param spuIds 去重的商品主键
     * @return 命中结果
     */
    List<SpuTagDTO> list(List<Long> spuIds);
}
