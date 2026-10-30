package com.newzkl.platform.base.biz.ai.model.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * AI 生成任务分页查询条件
 *
 * <p>既服务创作记录混排查询, 也服务按业务类型单独的过滤查询</p>
 *
 * <p>汇聚 {@code AiTaskDAO} 原 {@code getLwByTaskNo}、{@code getLwByIdempotentKey}、
 * {@code getLwByVideoUpdate}、{@code getLwByScan}、{@code getLwByTaskNoAndStatus}、
 * {@code getLwByTaskNoAndStatuses} 与 {@code getLwByUnfinished} 的入参;
 * 账号、任务号、幂等键、视频版本、状态集合、到期时间字段为空时不追加对应条件,
 * 排序由排序标记显式指定。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AiTaskQuery extends PageQuery {

    /**
     * 业务类型
     * @ext 空表示不限类型, 混排生图与生视频
     */
    private AiEnum.TaskBizType bizType;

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

    /**
     * 账号 ID
     * @ext 汇聚自原 getLwByTaskNo/getLwByIdempotentKey 的账号入参, 为空时不追加条件
     */
    @JsonIgnore
    private Long accountId;

    /**
     * 本平台任务号
     * @ext 汇聚自原 getLwByTaskNo 等任务号定位入参, 为空时不追加条件
     */
    private String taskNo;

    /**
     * 幂等键
     * @ext 汇聚自原 getLwByIdempotentKey, 为空时不追加条件
     */
    private String idempotentKey;

    /**
     * 视频任务并发版本
     * @ext 汇聚自原 getLwByVideoUpdate, 为空时不追加条件
     */
    private Long videoVersion;

    /**
     * 任务状态集合
     * @ext 汇聚自原 getLwByScan/getLwByTaskNoAndStatuses/getLwByUnfinished,
     * 为空时不追加条件; 单状态查询用 {@link #status}
     */
    private List<AiEnum.TaskStatus> statuses;

    /**
     * 下次处理时间到期上限
     * @ext 汇聚自原 getLwByScan, 为空时不追加条件
     */
    private LocalDateTime nextActionDueTime;

    /**
     * 是否按主键倒序
     * @ext 仅创作记录分页置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderByIdDesc;

    /**
     * 是否按主键升序
     * @ext 仅未完成任务捡取置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderByIdAsc;

    /**
     * 是否按下次处理时间升序
     * @ext 仅视频到期扫描置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderByNextActionAtAsc;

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
        ID_ASC(1, "id", "ASC"),
        /**
         * 排序项
         */
        NEXT_ACTION_ASC(2, "next_action_at", "ASC"),
        /**
         * 排序项
         */
        ID_DESC(3, "id", "DESC"),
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
