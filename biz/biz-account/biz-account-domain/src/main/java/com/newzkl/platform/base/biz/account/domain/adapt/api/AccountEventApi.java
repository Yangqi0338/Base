package com.newzkl.platform.base.biz.account.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * 账户业务事件出站端口
 *
 * <p>领域层只依赖本端口发布事件, 具体发 MQ 由基础设施实现(拆服务时只改实现, 领域层零改动)。</p>
 */
public interface AccountEventApi {

    /**
     * 账号注册成功(入驻)发布事件, 会员/商户类身份统合一并通过本端口
     *
     * @param accountId 新账号id(归属主体)
     * @param identity  注册身份(消费端据此分流会员/商户)
     */
    void publishAccountRegistered(Long accountId, AccountEnum.Identity identity);
}