package com.newzkl.platform.base.biz.account.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.time.LocalDateTime;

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

    /**
     * 门店新增会员发布数据集存证事件 (免费存证, 消费端回查会员档案组装快照)
     *
     * @param memberId   新会员id(归属主体)
     * @param occurredAt 会员新增发生时间
     */
    void publishMemberDatasetRegister(Long memberId, LocalDateTime occurredAt);

    /**
     * 门店会员信息更新发布数据集存证事件 (档案字段有效变化时投递, 每次更新独立事件)
     *
     * @param memberId   更新会员id(归属主体)
     * @param occurredAt 会员更新发生时间
     */
    void publishMemberDatasetUpdate(Long memberId, LocalDateTime occurredAt);
}