package com.newzkl.platform.base.biz.account.domain.adapt.api;

/**
 * 账户业务事件出站端口
 *
 * <p>领域层只依赖本端口发布事件, 具体发 MQ 由基础设施实现(拆服务时只改实现, 领域层零改动)。</p>
 */
public interface AccountEventApi {

    /**
     * 新会员账号注册完成发布事件
     *
     * @param memberId 新账号id(=会员id)
     */
    void publishMemberRegister(Long memberId);
}