package com.newzkl.platform.base.biz.auth.model.oauth.req;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.auth.AuthEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import jakarta.validation.constraints.AssertFalse;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 登录请求参数
 *
 * @author muc_fang
 * @date 
 */
@Data
public class LoginReq {
    /**
     * 用户名
     *
     * <p>非 oauth 登录必填; oauth 登录(如小程序)可为空, 由第三方凭证换取后回填</p>
     */
    private String username;

    /**
     * 第三方 oauth 登录标识
     *
     * <p>微信等三方主动授权登录强制传 true; 为 true 时 username 允许为空</p>
     */
    private boolean oauth;

    /**
     * 微信手机号授权 code
     *
     * <p>小程序 {@code getPhoneNumber} 按钮回调的 {@code e.detail.code}, 后端换真实手机号;
     * 与 wxCode 为两个独立凭证, 各自单次有效</p>
     */
    private String phoneCode;

    /**
     * 用户密码
     */
    private String password;

    /**
     * 验证码
     */
    private String code;

    /**
     * 注册角色
     */
    private AccountEnum.Identity identity;

    /**
     * 登录类型
     */
    @NotNull(message = "登录类型不能为空")
    private AuthEnum.Type type;

    /**
     * 微信小程序登录 code
     *
     * <p>小程序端登录传入, 后端经 jscode2session 换 openId/unionId 并按身份回写;
     * PC 端不传, 不触发微信绑定。</p>
     */
    private String wxCode;

    /**
     * 邀请码
     */
    private String yqm;

    /**
     * 市场供应商账号ID，仅自动注册回退时使用，不参与邀请关系
     */
    private Long marketSupplierId;

    /** 注册渠道来源，1 为门店 */
    @JsonDeserialize(converter = ChannelSourceConverter.class)
    private AuthEnum.ChannelSource channelSource;

    /** 注册来源 ID，门店来源时为门店 ID */
    private Long channelSourceId;

    /**
     * 账号信息
     */
    private AccountInfo accountInfo;

    /**
     * 校验密码登录时密码是否为空
     *
     * @return 密码为空时返回 true
     */
    @AssertFalse(message = "密码不能为空")
    public boolean isPasswordBlank() {
        return type == AuthEnum.Type.PASSWORD && StrUtil.isBlank(password);
    }

    /**
     * 校验验证码登录时验证码是否为空
     *
     * @return 验证码为空时返回 true
     */
    @AssertFalse(message = "验证码不能为空")
    public boolean isCodeBlank() {
        return type == AuthEnum.Type.CODE && StrUtil.isBlank(code);
    }

    /**
     * 校验小程序登录时微信凭证是否为空
     *
     * @return 微信凭证为空时返回 true
     */
    @AssertFalse(message = "微信登录凭证不能为空")
    public boolean isWxCodeBlank() {
        return type == AuthEnum.Type.WX_MINIAPP && StrUtil.isBlank(wxCode);
    }

    /**
     * 校验非 oauth 登录时用户名是否为空
     *
     * @return 非 oauth 且用户名为空时返回 true
     */
    @AssertFalse(message = "用户名不能为空")
    public boolean isUsernameBlank() {
        return !oauth && StrUtil.isBlank(username);
    }

    /**
     * 校验小程序登录时手机号授权 code 是否为空
     *
     * @return 手机号授权 code 为空时返回 true
     */
    @AssertFalse(message = "微信手机号授权凭证不能为空")
    public boolean isPhoneCodeBlank() {
        return type == AuthEnum.Type.WX_MINIAPP && StrUtil.isBlank(phoneCode);
    }

}
