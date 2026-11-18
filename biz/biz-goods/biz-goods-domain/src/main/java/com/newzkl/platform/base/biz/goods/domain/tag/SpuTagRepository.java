package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import java.util.List;

/**
 * 商品标签结果持久化端口
 */
public interface SpuTagRepository {
    /**
     * 按唯一关系批量幂等维护
     * @param tags 当前命中结果
     */
    void upsertBatch(List<SpuTagDTO> tags);
    /**
     * 批量取得当前结果
     * @param spuIds 去重的商品主键
     * @return 命中结果
     */
    List<SpuTagDTO> list(List<Long> spuIds);
    /**
     * 按标签编码批量取得持久化结果
     * @param codes 标签定义
     * @return 持久化结果
     */
    List<SpuTagDTO> listByCodes(List<SpuTagDefinition> codes);
    /**
     * 批量移除同一编码的命中结果
     * @param code 标签定义
     * @param spuIds 去重的商品主键
     */
    void removeBatch(SpuTagDefinition code, List<Long> spuIds);
}
