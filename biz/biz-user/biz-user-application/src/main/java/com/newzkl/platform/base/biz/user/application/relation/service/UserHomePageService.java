package com.newzkl.platform.base.biz.user.application.relation.service;

import com.newzkl.platform.base.biz.user.model.relation.res.UserHomePageRes;

/**
 * 用户个人主页应用服务
 *
 * <p>实时编排本域关注/互动数据与跨域会员资料/门店/铺货数据, 拼成个人主页视图。
 * 跨域取数一律经本域出站端口, 不直接依赖他域 facade。</p>
 *
 * @author KC
 */
public interface UserHomePageService {

    /**
     * 查询用户个人主页信息
     *
     * @param userId 目标用户ID
     * @param currentUserId 当前登录账号ID, 未登录传 null
     * @return 个人主页信息
     */
    UserHomePageRes getUserHomePage(Long userId, Long currentUserId);
}