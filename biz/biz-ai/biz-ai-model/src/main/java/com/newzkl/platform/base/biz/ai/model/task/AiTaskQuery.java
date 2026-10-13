package com.newzkl.platform.base.biz.ai.model.task;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 生成任务分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AiTaskQuery extends PageQuery {

    /**
     * 任务状态
     */
    private AiEnum.TaskStatus status;

    /**
     * 场景代码
     * @ext 生图取场景枚举名
     */
    @Size(max = 32)
    private String scene;

    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }
}
