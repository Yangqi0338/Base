package com.newzkl.platform.base.biz.user.model.team.res;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 我的团队成员明细出参项
 *
 * <p>一行一个被邀账号, 只回展示字段, 手机号已脱敏</p>
 *
 * @author noah
 */
@Data
public class TeamInviteeRes implements Serializable {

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

    /**
     * 该成员的直推人数
     *
     * @ext 口径 invite_account_id = 该成员, 不含间推; 无被邀记录为 0
     */
    private Long inviteeCount;
}
