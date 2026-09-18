package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 会员展示资料 RPC 出参
 *
 * <p>供跨域渲染个人主页使用, 只含展示字段</p>
 *
 * @author KC
 */
@Data
public class MemberBriefRpcVO implements Serializable {

    /**
     * 账号ID
     * @ext 与身份表主键同值
     */
    private Long accountId;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String head;

    /**
     * 个人主页背景图
     */
    private String backgroundImg;
}