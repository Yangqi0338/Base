package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import java.util.List;

/**
 * 商品标签结果维护
 */
public interface SpuTagDomain {
    /**
     * 应用可信维护方的明确判定
     * @param tag 判定结果与维护来源
     * @param hit 是否明确命中
     */
    void maintain(SpuTagDTO tag, boolean hit);
    /**
     * 批量读取当前结果
     * @param spuIds 平台商品主键
     * @return 当前结果，空输入不查全表
     */
    List<SpuTagDTO> list(List<Long> spuIds);
}
