package com.newzkl.platform.base.biz.ai.infrastructure.metering.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 调用日志 DO（每次 AI 调用自动记录 token 消耗）
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("ai_call_log")
public class AiCallLogDO extends BaseDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 账号 ID（租户隔离） */
    private Long accountId;

    /** 身份（SUPPLIER/CHANNEL/MEMBER/ADMIN 等） */
    private String identity;

    /** 端（ADMIN/PARTNER/CHANNEL/SUPPLIER/MMT） */
    private String client;

    /** Agent 类型（BI_ASSISTANT/SELECTION/SHOPPING_GUIDE/LISTING/GENERAL_ASSISTANT） */
    private String agentType;

    /** 会话 ID（内存会话，服务重启后失效更换） */
    private String sessionId;

    /**
     * 单次调用 ID
     * @ext 每次 AI 调用生成一个雪花，用于区分同一会话内的多次调用
     */
    private String callId;

    /** 调用类型（CHAT/EMBEDDING/IMAGE/VIDEO） */
    private String callType;

    /** 模型名（deepseek-v3 / text-embedding-v3 / 等） */
    private String modelName;

    /** 输入 token 数 */
    private Long inputTokens;

    /** 输出 token 数 */
    private Long outputTokens;

    /** 总 token 数 */
    private Long totalTokens;

    /** 耗时（毫秒） */
    private Long durationMs;

    /** 是否成功 */
    private Boolean success;

    /** 错误信息（失败时） */
    private String errorMessage;
}
