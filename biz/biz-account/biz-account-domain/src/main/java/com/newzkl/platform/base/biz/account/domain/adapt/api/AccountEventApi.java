package com.newzkl.platform.base.biz.account.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * 账户业务事件出站端口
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