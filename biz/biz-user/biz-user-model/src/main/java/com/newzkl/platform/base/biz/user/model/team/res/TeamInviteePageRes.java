package com.newzkl.platform.base.biz.user.model.team.res;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 我的团队成员分页出参
 *
 * <p>total 即直邀总人数, 与汇总接口同口径</p>
 *
 * @author noah
 */
@Data
public class TeamInviteePageRes implements Serializable {

    /**
     * 直邀总人数
     */
    private Long total;

    /**
     * 明细列表
     */
    private List<TeamInviteeRes> list;
}
