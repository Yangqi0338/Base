package com.newzkl.platform.base.biz.user.infrastructure.token.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI Token 账户 DO
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("ai_token_account")
public class AiTokenAccountDO extends BaseDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 账号 ID */
    private Long accountId;

    /** 身份 */
    private String identity;

    /** 剩余 Token */
    private Long remainingToken;

    /** 累计购买 */
    private Long totalPurchased;

    /** 累计消耗 */
    private Long totalConsumed;
}
