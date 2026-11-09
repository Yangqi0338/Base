package com.newzkl.platform.base.biz.ai.model.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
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
public class AiModelQuery extends BizPageQuery {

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
}
