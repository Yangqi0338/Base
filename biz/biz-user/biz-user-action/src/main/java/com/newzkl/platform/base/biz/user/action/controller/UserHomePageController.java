package com.newzkl.platform.base.biz.user.action.controller;

import com.newzkl.platform.base.biz.user.application.relation.service.UserHomePageService;
import com.newzkl.platform.base.biz.user.model.relation.res.UserHomePageRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户-个人主页
 *
 * <p>实时编排 4 个域的数据拼成主页视图, 出参字段沿用旧
 * {@code UserHomePageRes} 契约</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("/user")
@Slf4j
@RequiredArgsConstructor
public class UserHomePageController {

    private final UserHomePageService userHomePageService;

    /**
     * 查询用户个人主页信息
     *
     * @param userId 目标用户ID, 不传取当前账号
     * @return 个人主页信息
     */
    @GetMapping("/homePage")
    public PlatformResult<UserHomePageRes> userHomePage(@RequestParam(required = false) Long userId) {
        Long currentUserId = SecurityUtils.getAccountId();
        Long targetUserId = userId != null ? userId : currentUserId;
        log.info("查询用户{}的个人主页, 当前账号={}", targetUserId, currentUserId);
        return PlatformResult.success(userHomePageService.getUserHomePage(targetUserId, currentUserId));
    }
}