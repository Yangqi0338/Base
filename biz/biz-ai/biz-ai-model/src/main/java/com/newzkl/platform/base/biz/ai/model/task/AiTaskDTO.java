package com.newzkl.platform.base.biz.ai.model.task;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 生成任务持久化数据
 *
 * <p>生图/生视频共用一张任务表, 差异只在产出载体与供应商通道</p>
 */
@Data
public class AiTaskDTO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 本平台任务号
     * @ext 兼作钱包动账的业务单号
     */
    private String taskNo;

    /**
     * 业务类型
     */
    private AiTaskBizType bizType;

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 使用的模型 ID
     */
    private Long modelId;

    /**
     * 场景代码
     * @ext 生图取场景枚举名, 生视频取视频场景码
     */
    private String scene;

    /**
     * 任务状态
     */
    private AiTaskStatus status;

    /**
     * 供应商任务号
     */
    private Long providerTaskId;

    /**
     * 供应商任务状态快照
     * @ext 供应商侧状态值, 便于排障
     */
    private Integer providerStatus;

    /**
     * 冻结消耗
     * @ext 预扣时冻结, 返还与核销一律读此快照
     */
    private Money cost;

    /**
     * 模型成本
     * @ext 平台成本的冻结快照, 仅用于调用日志计费展示
     */
    private Money modelCost;

    /**
     * 计费张数
     * @ext 按张计费的产出张数快照, 返还与对账读此值
     */
    private Integer quantity;

    /**
     * 供应商提交尝试次数
     * @ext 用于日志判定是否重试后达成
     */
    private Integer attemptCount;

    /**
     * 请求参数快照
     * @ext JSON 字符串
     */
    private String requestParams;

    /**
     * 供应商原始产出地址
     * @ext JSON 数组字符串; 出图成功即落库, 转存完成前不对外展示
     */
    private List<String> providerUrls;

    /**
     * 我方存储产出地址
     * @ext JSON 数组字符串; 全部转存成功后才落库, 对外展示一律取此值
     */
    private List<String> ossUrls;

    /**
     * 结果明细
     * @ext 供应商返回的完整结果 JSON, 供排障与介质专属字段(时长/尺寸)承载
     */
    private String resultDetail;

    /**
     * 失败原因
     */
    private String errorMsg;

    /**
     * 幂等键
     * @ext 与账号组成唯一索引, 防重复建任务
     */
    private String idempotentKey;

    /**
     * 完成时间
     */
    private LocalDateTime finishTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
