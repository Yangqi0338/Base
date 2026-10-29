package com.newzkl.platform.base.biz.ai.model.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;



import lombok.EqualsAndHashCode;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * AI 模型场景查询条件
 *
 * <p>汇聚 {@code AiModelSceneDAO} 原 {@code getLwByModelIdAndSceneCode}、
 * {@code getLwByEnabledScene} 与 {@code getLwByModelId} 的入参: 场景编码、启用状态为空时不追加对应条件。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AiModelSceneQuery extends QuerySupport {

    /**
     * 模型 ID
     * @ext 模型场景均按模型定位, 恒传非空
     */
    private Long modelId;

    /**
     * 场景编码
     * @ext 为空时不追加条件
     */
    private String sceneCode;

    /**
     * 是否启用(0-禁用, 1-启用)
     * @ext 为空时不追加条件
     */
    private Integer enabled;

    /**
     * 是否按主键升序
     * @ext 仅关联场景列表查询置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderByIdAsc;
}
