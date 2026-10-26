package com.newzkl.platform.base.biz.user.domain.adapt.api;

import com.newzkl.platform.base.biz.user.model.invite.dto.WxacodeDTO;

/**
 * 微信小程序码出站端口(biz-user → 微信开放平台)
 *
 * <p>按出站调用规范: 端口落 domain {@code adapt/api}, 实现落 infrastructure
 * {@code adapt/api} 委托 {@code gateway/wechatma} 出站网关, 领域层不见 HTTP 细节。</p>
 */
public interface WxacodeApi {

    /**
     * 按 query 取小程序码(getwxacode, page 由 infra 配置拼接)
     *
     * @param query 页面 query 串(如 {@code inviteCode=xx&imUserId=xx}, 值已 URL 编码)
     * @return 码图二进制, 微信侧失败抛 {@code PlatformException}
     */
    WxacodeDTO fetchInviteQrcode(String query);
}
