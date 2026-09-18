package com.newzkl.platform.base.biz.user.domain.adapt.api;

/**
 * 会员资料出站端口(biz-user → biz-account)
 *
 * <p>按 biz 间调用规范: 端口落 domain {@code adapt/api}, 实现落 infrastructure
 * {@code adapt/api} 以 {@code @RpcReference} 调对端 {@code AccountFacade},
 * 单体 ↔ 微服务可切换</p>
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