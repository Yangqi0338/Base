package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 按昵称查会员入参
 *
 * @author KC
 */
@Data
public class MemberNicknameRpcQuery implements Serializable {

    /**
     * 会员昵称
     */
    private String nickname;

    /**
     * 构造按昵称查会员入参
     *
     * @param nickname 会员昵称
     * @return 查询入参
     */
    public static MemberNicknameRpcQuery of(String nickname) {
        MemberNicknameRpcQuery query = new MemberNicknameRpcQuery();
        query.setNickname(nickname);
        return query;
    }
}
