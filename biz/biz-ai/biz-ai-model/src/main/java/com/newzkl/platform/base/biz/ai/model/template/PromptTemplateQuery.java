package com.newzkl.platform.base.biz.ai.model.template;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;


import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import java.util.Collection;


import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 平台提示词模板分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PromptTemplateQuery extends BizPageQuery {

    /**
     * 模板类型
     */
    @Size(max = 64)
    @Pattern(regexp = "[A-Z0-9_]*")
    private String type;

    /**
     * 单个使用场景代码
     */
    @Size(max = 64)
    @Pattern(regexp = "[A-Z0-9_]*")
    private String sceneCode;

    /**
     * 提示词分类
     */
    private AiEnum.PromptCategory category;

    /**
     * 展示名称关键字
     */
    @Size(max = 128)
    private String name;

    /**
     * 启用状态
     */
    private CommonEnum.YesOrNo status;

    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "sort,id", "DESC");

        /**
         * 排序编码
         */
        private final Integer code;

        /**
         * 排序字段, 多字段逗号分隔
         */
        private final String field;

        /**
         * 排序方向, 多字段逗号分隔
         */
        private final String mode;
    }
}
