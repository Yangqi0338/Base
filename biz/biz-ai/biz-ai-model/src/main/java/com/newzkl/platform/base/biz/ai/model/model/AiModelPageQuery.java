package com.newzkl.platform.base.biz.ai.model.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 模型分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AiModelPageQuery extends PageQuery {

    /**
     * 模型能力类型
     * @ext 空则查全部
     */
    private AiEnum.ModelType modelType;
}