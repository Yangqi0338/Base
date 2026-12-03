package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.time.LocalDateTime;

/**
 * AI 生成任务数据实体
 *
 * <p>生图/生视频共用一张任务表, 差异只在产出载体与供应商通道</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_task")
@TableIndexes({
        @TableIndex(name = "task_no", type = IndexTypeEnum.UNIQUE, fields = {"taskNo"}),
        @TableIndex(name = "account_type_idempotent", type = IndexTypeEnum.UNIQUE,
                fields = {"accountId", "bizType", "idempotentKey"}),
        @TableIndex(name = "account_type_status", fields = {"accountId", "bizType", "status", "delFlag", "id"}),
        @TableIndex(name = "account_batch", fields = {"accountId", "batchNo", "delFlag", "id"}),
        @TableIndex(name = "video_due", fields = {"bizType", "status", "nextActionAt", "delFlag", "id"})
})
public class AiTaskDO extends BaseDO {

    /**
     * 本平台任务号
     * @ext 兼作钱包动账的业务单号
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String taskNo;

    /**
     * 批次号
     * @ext 服务端分配, 同批次任务共享; 单任务入口按批次 1 分配
     */
    @ColumnType(length = 64)
    private String batchNo;

    /**
     * 业务类型
     */
    @ColumnNotNull(true)
    @ColumnType(length = 32)
    private AiEnum.TaskBizType bizType;

    /**
     * 账号 ID
     */
    @ColumnNotNull(true)
    private Long accountId;

    /**
     * 使用的模型 ID
     */
    private Long modelId;

    /**
     * 场景代码
     * @ext 生图取场景枚举名, 生视频取视频场景码
     */
    @ColumnNotNull(true)
    @ColumnType(length = 32)
    private String scene;

    /**
     * 模板类目（使用场景）
     * @ext 前端选择模板类目传入，AI创建保存在任务，前端经 /material/upload 转素材时携带
     */
    @ColumnType(length = 32)
    private AiEnum.PromptCategory category;

    /**
     * 任务状态
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private AiEnum.TaskStatus status;

    /**
     * 供应商任务号
     */
    private Long providerTaskId;

    /**
     * 供应商任务状态快照
     */
    private Integer providerStatus;

    /**
     * 冻结消耗
     * @ext 算力(个); 返还与核销一律读此快照
     */
    @ColumnNotNull(true)
    private Long cost;

    /**
     * 模型成本
     * @ext 算力(个); 平台成本冻结快照, 仅用于调用日志计费展示
     */
    private Long modelCost;

    /**
     * 计费张数
     * @ext 按张计费的产出张数快照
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
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String requestParams;

    /**
     * 供应商原始产出地址
     * @ext JSON 数组字符串; 出图成功即落库, 转存完成前不对外展示
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String providerUrls;

    /**
     * 我方存储产出地址
     * @ext JSON 数组字符串; 全部转存成功后才落库, 对外展示一律取此值
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String ossUrls;

    /**
     * 结果明细
     * @ext 供应商返回的完整结果 JSON, 承载介质专属字段(时长/尺寸)
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String resultDetail;

    /**
     * 失败原因
     */
    @ColumnType(length = 500)
    private String errorMsg;

    /**
     * 幂等键
     * @ext 与账号、业务类型组成唯一索引
     */
    @ColumnType(length = 64)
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
    @ColumnType(value = MysqlTypeConstant.TEXT)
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
}
