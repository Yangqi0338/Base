package com.newzkl.platform.base.common.ddd.model.vo;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.io.Serializable;
import java.util.List;

/**
 * 商品标签分组
 * @param spuId 平台原始商品主键
 * @param tags 标签集合
 */
@RecordBuilder
public record SpuTagsVO(Long spuId, List<DisplayTagVO> tags) implements Serializable {
}
