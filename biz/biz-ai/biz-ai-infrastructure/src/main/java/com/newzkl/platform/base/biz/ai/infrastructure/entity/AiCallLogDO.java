package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 调用日志（每次 AI 调用自动记录 token 消耗）
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("ai_call_log")
public class AiCallLogDO extends BaseDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 账号 ID
     * @ext 租户隔离字段
     */
    private Long accountId;

    /**
     * 身份
     */
    private String identity;

    /**
     * 端
     */
    private String client;

    /**
     * Agent 类型
     * @ext 取 AiAgentType 枚举名
     */
    private String agentType;

    /**
     * 会话 ID+
     * @ext 会话为内存态, 服务重启后失效更换
     */
    private String sessionId;

    /**
     * 单次调用 ID
     * @ext 每次 AI 调用生成一个雪花, 用于区分同一会话内的多次调用
     */
    private String callId;

    /**
     * 调用类型
     * @ext 本表仅承载 token 计量类调用（对话/嵌入），当前恒为 CHAT
     * @ext 按次计费的任务类调用（生图/生视频）落 ai_task_call_log，不写本表
     */
    private String callType;

    /**
     * 模型名
     */
    private String modelName;

    /**
     * 输入 token 数
     */
    private Long inputTokens;

    /**
     * 输出 token 数
     */
    private Long outputTokens;

    /**
     * 总 token 数
     */
    private Long totalTokens;

    /**
     * 耗时（毫秒）
     */
    private Long durationMs;

    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 错误信息（失败时）
     */
    private String errorMessage;
}