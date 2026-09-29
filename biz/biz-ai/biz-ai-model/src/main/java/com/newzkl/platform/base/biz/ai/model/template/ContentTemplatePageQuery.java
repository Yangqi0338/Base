package com.newzkl.platform.base.biz.ai.model.template;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台内容模板分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ContentTemplatePageQuery extends PageQuery {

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

    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }
}
