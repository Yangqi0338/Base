package com.newzkl.platform.base.biz.ai.model.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 生成任务分页查询条件
 *
 * <p>既服务创作记录混排查询, 也服务按业务类型单独的过滤查询;
 * 账号、任务号、批次号、幂等键、视频版本、状态集合、到期时间字段为空时不追加对应条件,
 * 排序由排序标记显式指定</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AiTaskQuery extends BizPageQuery {

    /**
     * 业务类型
     * @ext 空表示不限类型, 混排生图与生视频
     */
    private AiEnum.TaskBizType bizType;

    /**
     * 场景代码
     * @ext 生图取场景枚举名
     */
    @Size(max = 32)
    private String scene;

    /**
     * 本平台任务号
     * @ext 为空时不追加条件
     */
    private String taskNo;

    /**
     * 批次号
     * @ext 为空时不追加条件
     */
    private String batchNo;

    /**
     * 幂等键
     * @ext 为空时不追加条件
     */
    private String idempotentKey;

    /**
     * 视频任务并发版本
     * @ext 为空时不追加条件
     */
    private Long videoVersion;

    /**
     * 任务状态集合
     */
    private List<AiEnum.TaskStatus> statuses;
    public void setStatus(AiEnum.TaskStatus status){
        this.statuses = doWrapperList(this.statuses, status);
    }

    /**
     * 下次处理时间到期上限
     * @ext 为空时不追加条件
     */
    private LocalDateTime nextActionDueTime;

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
         * 排序项
         */
        DEFAULT(-1, "id", "DESC"),
        /**
         * 排序项
         */
        NEXT_ACTION(1, "next_action_at", "DESC"),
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
