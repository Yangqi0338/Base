package com.newzkl.platform.base.biz.user.action.controller;

import com.newzkl.platform.base.biz.user.domain.service.UserTeamDomain;
import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteePageRes;
import com.newzkl.platform.base.biz.user.model.team.res.TeamSummaryRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 我的团队
 *
 * <p>直邀口径: 只统计当前账号直接邀请的账号, 不含下级的下级</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/user/team")
@Slf4j
@RequiredArgsConstructor
@FuncPermission("我的团队")
public class UserTeamController {

    private final UserTeamDomain userTeamDomain;

    /**
     * 团队汇总
     *
     * <p>卡片数据: 直邀总人数 + 我的邀请人昵称, 账号ID取登录态</p>
     *
     * @return 汇总出参
     */
    @GetMapping("/summary")
    @ApiPending
    public PlatformResult<TeamSummaryRes> summary() {
        Long accountId = SecurityUtils.getAccountId();
        return PlatformResult.success(userTeamDomain.teamSummary(accountId));
    }

    /**
     * 团队明细分页
     *
     * <p>我直接邀请的账号列表, 按邀请时间倒序, 手机号已脱敏, 账号ID取登录态</p>
     *
     * @param pageNo   当前页 (1 起, 可空)
     * @param pageSize 每页数量 (可空)
     * @return 直邀分页结果
     */
    @GetMapping("/invitees")
    @ApiPending
    public PlatformResult<TeamInviteePageRes> invitees(@RequestParam(required = false) Integer pageNo,
                                                       @RequestParam(required = false) Integer pageSize) {
        Long accountId = SecurityUtils.getAccountId();
        log.info("查团队明细, accountId={}, pageNo={}, pageSize={}", accountId, pageNo, pageSize);
        return PlatformResult.success(userTeamDomain.inviteePage(accountId, pageNo, pageSize));
    }
}
