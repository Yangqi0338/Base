package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 直邀账号明细 RPC 出参项
 *
 * <p>只回展示字段, 手机号已按中间四位掩码脱敏, 明文不出账户域</p>
 *
 * @author noah
 */
@Data
public class InviteePageRpcItem implements Serializable {

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String head;

    /**
     * 脱敏手机号 (151****5678 形态, 无手机号为空串)
     */
    private String maskedPhone;

    /**
     * 邀请时间
     *
     * @ext 取被邀账号注册时间, 注册成功即邀请成功
     */
    private LocalDateTime inviteTime;
}
