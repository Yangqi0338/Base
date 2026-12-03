package com.newzkl.platform.base.biz.ai.model.task;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 生成任务数据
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
     * 批次号
     * @ext 服务端分配, 同批次任务共享; 单任务入口按批次 1 分配
     */
    private String batchNo;

    /**
     * 业务类型
     */
    private AiEnum.TaskBizType bizType;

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
     * 模板类目（使用场景）
     * @ext 前端选择模板类目传入，AI创建保存在任务，前端经 /material/upload 转素材时携带
     */
    private AiEnum.PromptCategory category;

    /**
     * 任务状态
     */
    private AiEnum.TaskStatus status;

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
     * @ext 算力(个); 预扣时冻结, 返还与核销一律读此快照
     */
    private Long cost;

    /**
     * 模型成本
     * @ext 算力(个); 平台成本的冻结快照, 仅用于调用日志计费展示
     */
    private Long modelCost;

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
     * @ext 转存完成前不对外展示
     */
    private List<String> providerUrls;

    /**
     * 我方存储产出地址
     * @ext 对外展示一律取此值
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
     * 视频并发版本
     */
    private Long videoVersion;

    /**
     * 视频最终提交参数
     * @ext 已补齐模型默认值的 JSON 快照
     */
    private String videoSubmitParams;

    /**
     * 下次推进时间
     */
    private LocalDateTime nextActionAt;

    /**
     * 供应商提交开始时间
     */
    private LocalDateTime providerSubmittedAt;

    /**
     * 供应商结果有效截止时间
     */
    private LocalDateTime hardDeadline;

    /**
     * 供应商追踪号
     */
    private String providerTraceId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
