package com.newzkl.platform.base.biz.ai.model.calllog;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 调用日志数据
 *
 * <p>追加写入, 一行 = 一次模型调用尝试; 重试产生多行</p>
 */
@Data
public class AiTaskCallLogDTO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 调用流水号
     * @ext 运营日志列表的「调用ID」
     */
    private String callNo;

    /**
     * 关联任务号
     * @ext 生图/生视频任务表主键号, 跨类型仅作关联
     */
    private String taskNo;

    /**
     * 业务类型
     */
    private AiEnum.TaskBizType bizType;

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 调用场景代码
     * @ext 生图取场景枚举名
     */
    private String scene;

    /**
     * 调用场景展示名
     * @ext 写入时快照; 日志域不依赖具体场景字典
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
     * 是否重试后达成
     */
    private Boolean retried;

    /**
     * 第几次尝试
     * @ext 从 1 开始
     */
    private Integer attempt;

    /**
     * 耗时
     * @ext 单位毫秒
     */
    private Long durationMs;

    /**
     * 模型成本
     * @ext 平台付给供应商的成本价快照
     */
    private Money modelCost;

    /**
     * 营收
     * @ext 向供应商收取的售价快照
     */
    private Money revenue;

    /**
     * 计费张数
     * @ext 按张计费的产出张数, 与成本/营收同源
     */
    private Integer quantity;

    /**
     * 供应商任务号
     */
    private Long providerTaskId;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 链路追踪 ID
     */
    private String traceId;

    /**
     * 输入摘要
     * @ext 请求参数/short 描述, 供运营排障
     */
    private String requestSummary;

    /**
     * 调用时间
     */
    private LocalDateTime createTime;
}
