package com.newzkl.platform.base.biz.ai.model.template;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Collection;

/**
 * 平台提示词模板分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PromptTemplatePageQuery extends PageQuery {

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
     * 展示名称关键字
     */
    @Size(max = 128)
    private String name;

    /**
     * 启用状态
     */
    @Min(0)
    @Max(1)
    private Integer status;

    /**
     * 场景过滤命中的模板 ID 集合（内部字段，不参与接口绑定）
     */
    @JsonIgnore
    private Collection<Long> templateIds;

    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }
}
