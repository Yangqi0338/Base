package com.newzkl.platform.base.biz.ai.model.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 模型分页查询
 *
 * <p>汇聚 {@code AiModelDAO} 原 {@code getLwByModelCode} 与 {@code getLwByIds} 的入参:
 * 模型编码、模型主键集合为空时不追加对应条件。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AiModelPageQuery extends PageQuery {

    /**
     * 模型能力类型
     * @ext 空则查全部
     */
    private AiEnum.ModelType modelType;

    /**
     * 模型编码
     * @ext 汇聚自原 getLwByModelCode, 为空时不追加条件
     */
    private String modelCode;

    /**
     * 模型主键集合
     * @ext 汇聚自原 getLwByIds, 为空时不追加条件
     */
    private List<Long> idList;

    /**
     * 是否按主键倒序
     * @ext 仅分页查询置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderByIdDesc;
}
