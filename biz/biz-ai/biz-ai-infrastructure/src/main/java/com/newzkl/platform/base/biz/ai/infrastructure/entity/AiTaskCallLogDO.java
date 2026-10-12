package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * AI 调用日志数据实体
 *
 * <p>追加写入, 一行 = 一次模型调用尝试; 生图/生视频共用</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_task_call_log")
@TableIndexes({
        @TableIndex(name = "call_no", type = IndexTypeEnum.UNIQUE, fields = {"callNo"}),
        @TableIndex(name = "task_no", fields = {"taskNo"}),
        @TableIndex(name = "create_time", fields = {"createTime", "delFlag", "id"}),
        @TableIndex(name = "account_time", fields = {"accountId", "createTime", "delFlag", "id"})
})
public class AiTaskCallLogDO extends BaseDO {

    /**
     * 调用流水号
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String callNo;

    /**
     * 关联任务号
     */
    @ColumnType(length = 64)
    private String taskNo;

    /**
     * 业务类型
     * @ext 取 AiTaskBizType 枚举名
     */
    @ColumnNotNull(true)
    @ColumnType(length = 32)
    private String bizType;

    /**
     * 账号 ID
     */
    @ColumnNotNull(true)
    private Long accountId;

    /**
     * 调用场景代码
     */
    @ColumnType(length = 32)
    private String scene;

    /**
     * 调用场景展示名
     * @ext 写入时快照
     */
    @ColumnType(length = 32)
    private String sceneName;

    /**
     * 模型/接口名
     */
    @ColumnType(length = 64)
    private String model;

    /**
     * 调用状态
     * @ext 取 AiTaskCallLogStatus 状态码
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private Integer status;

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
     * @ext 金额(分)
     */
    private Money modelCost;

    /**
     * 营收
     * @ext 金额(分)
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
    @ColumnType(length = 64)
    private String errorCode;

    /**
     * 错误信息
     */
    @ColumnType(length = 500)
    private String errorMsg;

    /**
     * 链路追踪 ID
     */
    @ColumnType(length = 64)
    private String traceId;

    /**
     * 输入摘要
     * @ext 请求参数/场景提示词
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String requestSummary;
}
