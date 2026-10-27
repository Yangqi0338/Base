package com.newzkl.platform.base.biz.user.domain.adapt.api;

/**
 * 会员资料出站端口
 *
 * @author KC
 */
public interface MemberBriefApi {

    /**
     * 按账号查会员展示资料
     *
     * @param accountId 账号ID
     * @return 会员展示资料, 不存在返回 null
     */
    MemberBriefVO memberBrief(Long accountId);
}