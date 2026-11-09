package com.newzkl.platform.base.biz.ai.model.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;





import lombok.Getter;
import lombok.AllArgsConstructor;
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
    private CommonEnum.YesOrNo enabled;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 排序项
         */
        DEFAULT(-1, "id", "DESC"),
        ;

        /**
         * 排序编码
         */
        private final Integer code;

        /**
         * 排序字段
         */
        private final String field;

        /**
         * 排序方向
         */
        private final String mode;
    }
}
