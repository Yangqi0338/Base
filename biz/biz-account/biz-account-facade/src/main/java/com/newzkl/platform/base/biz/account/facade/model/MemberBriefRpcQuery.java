package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 查会员展示资料入参
 *
 * @author KC
 */
@Data
public class MemberBriefRpcQuery implements Serializable {

    /**
     * 账号ID
     *
     * @ext 与身份表主键同值
     */
    private Long accountId;

    /**
     * 构造查会员展示资料入参
     *
     * @param accountId 账号ID
     * @return 查询入参
     */
    public static MemberBriefRpcQuery of(Long accountId) {
        MemberBriefRpcQuery query = new MemberBriefRpcQuery();
        query.setAccountId(accountId);
        return query;
    }
}
