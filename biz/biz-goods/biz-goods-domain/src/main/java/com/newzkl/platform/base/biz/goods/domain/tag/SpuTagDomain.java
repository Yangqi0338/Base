package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import java.util.List;

/**
 * 商品标签结果维护
 */
public interface SpuTagDomain {
    /**
     * 批量读取当前结果
     * @param spuIds 平台商品主键
     * @return 当前结果，空输入不查全表
     */
    List<SpuTagDTO> list(List<Long> spuIds);
    /**
     * 按标签编码批量读取持久化结果
     * @param codes 标签定义
     * @return 持久化结果
     */
    List<SpuTagDTO> listByCodes(List<SpuTagDefinition> codes);
    /**
     * 批量写入命中结果
     * @param tags 命中结果
     */
    void maintainBatch(List<SpuTagDTO> tags);
    /**
     * 批量移除同一编码的命中结果
     * @param code 标签定义
     * @param spuIds 平台商品主键
     */
    void removeBatch(SpuTagDefinition code, List<Long> spuIds);
}
