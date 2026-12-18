package com.newzkl.platform.base.biz.auth.model.oauth.req;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.enums.SmsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.auth.AuthEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 注册请求
 *
 * @author muc_fang
 * @date
 */
@Data
public class RegisterReq {

    /**
     * 注册身份, 为空时按当前端默认身份
     */
    private AccountEnum.Identity identity;

    /**
     * 注册来源类型
     *
     * <p>由登录回退注册透传, {@link AuthEnum.Type#WX_MINIAPP} 时手机号经微信主动授权校验, 跳过短信</p>
     */
    private AuthEnum.Type type;

    /**
     * 短信类型
     */
    private SmsEnum.Type smsType;

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private String password;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 短信验证码
     */
    @NotBlank
    private String code;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String head;

    /**
     * 邀请码
     */
    private String yqm;

    /**
     * 邀请人 ID
     */
    private Long inviteId;

    /**
     * 市场供应商账号ID，仅用于注册时初始化市场关系，不参与邀请关系
     */
    private Long marketSupplierId;

    /** 注册渠道来源，1 为门店 */
    @JsonDeserialize(converter = ChannelSourceConverter.class)
    private AuthEnum.ChannelSource channelSource;

    /** 注册来源 ID，门店来源时为门店 ID */
    private Long channelSourceId;

    /**
     * 是否同步注册 member 账号 (仅渠道商注册时生效)
     */
    private CommonEnum.YesOrNo createMember;

    /**
 * 微信小程序登录 code
 */
    private String wxCode;

    /**
     * 注册后是否自动登录
     *
     * <p>默认 true: 注册成功后回登录态返回 token; false 仅注册, token 为空</p>
     */
    private Boolean login = Boolean.TRUE;
}
