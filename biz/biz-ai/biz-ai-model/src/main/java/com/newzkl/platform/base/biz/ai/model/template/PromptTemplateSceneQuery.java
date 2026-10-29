package com.newzkl.platform.base.biz.ai.model.template;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;



import lombok.EqualsAndHashCode;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 提示词模板场景关联查询条件
 *
 * <p>汇聚 {@code PromptTemplateSceneDAO} 原 {@code getLwBySceneCode}、
 * {@code getLwByTemplateId} 与 {@code getLwByTemplateIdOrderById} 的入参: 字段为空时不追加对应条件。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PromptTemplateSceneQuery extends QuerySupport {

    /**
     * 模板主键
     * @ext 为空时不追加条件
     */
    private Long templateId;

    /**
     * 使用场景编码
     * @ext 为空时不追加条件
     */
    private String sceneCode;

    /**
     * 是否按主键升序
     * @ext 仅回填模板场景编码列表时置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderByIdAsc;
}
