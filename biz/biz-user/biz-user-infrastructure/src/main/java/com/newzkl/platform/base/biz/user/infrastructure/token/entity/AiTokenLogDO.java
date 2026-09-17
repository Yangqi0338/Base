package com.newzkl.platform.base.biz.user.infrastructure.token.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI Token 消耗日志 DO
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("ai_token_log")
public class AiTokenLogDO extends BaseDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 账号 ID */
    private Long accountId;

    /** 消耗数量 */
    private Long amount;

    /** 动作（CHAT / IMAGE / VIDEO） */
    private String action;

    /** 备注 */
    private String remark;
}
