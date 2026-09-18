package com.newzkl.platform.base.biz.user.domain.adapt.api;

import lombok.Data;

import java.io.Serializable;

/**
 * 会员展示资料
 *
 * <p>个人主页渲染所需字段</p>
 *
 * @author KC
 */
@Data
public class MemberBriefVO implements Serializable {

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