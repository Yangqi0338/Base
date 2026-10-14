package com.newzkl.platform.base.biz.ai.model.calllog;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 调用日志查询结果（运营日志列表）
 */
@Data
public class AiTaskCallLogRes {

    /**
     * 主键
     */
    private Long id;

    /**
     * 调用流水号
     */
    private String callNo;

    /**
     * 关联任务号
     */
    private String taskNo;

    /**
     * 业务类型
     */
    private AiEnum.TaskBizType bizType;

    /**
     * 业务类型展示名
     */
    private String bizTypeName;

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 账号名称
     * @ext 查询时按账号实时回填
     */
    private String accountName;

    /**
     * 调用场景代码
     */
    private String scene;

    /**
     * 调用场景展示名
     */
    private String sceneName;

    /**
     * 模型/接口名
     */
    private String model;

    /**
     * 调用状态
     */
    private AiEnum.TaskCallLogStatus status;

    /**
     * 调用状态展示名
     */
    private String statusName;

    /**
     * 是否重试后达成
     */
    private Boolean retried;

    /**
     * 第几次尝试
     */
    private Integer attempt;

    /**
     * 耗时(毫秒)
     */
    private Long durationMs;

    /**
     * 模型成本
     */
    private Money modelCost;

    /**
     * 营收
     */
    private Money revenue;

    /**
     * 计费张数
     */
    private Integer quantity;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 链路追踪 ID
     */
    private String traceId;

    /**
     * 输入摘要
     */
    private String requestSummary;

    /**
     * 调用时间
     */
    private LocalDateTime createTime;
}
