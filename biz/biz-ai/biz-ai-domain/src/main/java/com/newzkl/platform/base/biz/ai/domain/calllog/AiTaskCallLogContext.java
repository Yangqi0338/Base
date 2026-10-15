package com.newzkl.platform.base.biz.ai.domain.calllog;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 调用日志上下文
 *
 * <p>一次任务调用中不随"尝试次数/结果"变化的部分; 由业务领域(生图/生视频)按任务装配,
 * 日志领域据此落流水, 避免业务侧手拼日志持久化模型</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiTaskCallLogContext {

    /**
     * 业务类型
     */
    private AiEnum.TaskBizType bizType;

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 本平台任务号
     */
    private String taskNo;

    /**
     * 场景代码
     */
    private String scene;

    /**
     * 场景展示名
     * @ext 写入时快照, 日志域不识别具体场景字典
     */
    private String sceneName;

    /**
     * 模型/接口名
     */
    private String model;

    /**
     * 模型成本
     * @ext 定价快照
     */
    private Money modelCost;

    /**
     * 营收
     * @ext 定价快照
     */
    private Money revenue;

    /**
     * 计费张数
     */
    private Integer quantity;

    /**
     * 供应商任务号
     */
    private Long providerTaskId;

    /**
     * 输入摘要
     */
    private String requestSummary;

    /**
     * 错误码
     * @ext 供应商错误码或平台错误码, 发起前被拦截时取校验错误码
     */
    private String errorCode;

    /**
     * 链路追踪 ID
     */
    private String traceId;
}
