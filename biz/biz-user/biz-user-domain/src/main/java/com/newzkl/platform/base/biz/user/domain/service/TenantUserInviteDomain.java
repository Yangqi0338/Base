package com.newzkl.platform.base.biz.user.domain.service;

import com.newzkl.platform.base.biz.user.model.invite.res.GroupQrcodeRes;
import com.newzkl.platform.base.biz.user.model.invite.res.InviteQrcodeRes;

/**
 * 用户邀请领域服务
 *
 * <p>本期只含小程序码生成(query 组装 + 码图获取); 邀请绑定落库/奖励为后续扩展, 未签不施工。</p>
 */
public interface TenantUserInviteDomain {

    /**
     * 生成邀请小程序码
     *
     * <p>走微信 {@code getwxacode}(path ≤128 字符可带 query, <b>appid 终身总量 10 万</b>,
     * 网关侧计数告警): query = {@code inviteCode=<邀请码>&imUserId=<imUserId>},
     * 落地页 onLoad 直接收到两个参数, 无需 scene 拼接与解析。码图 base64 返回,
     * 海报合成由前端 canvas 负责。</p>
     *
     * @param inviteCode 邀请码(前端传入, 如 o8t744)
     * @param imUserId   邀请人 IM 用户ID(前端传入, 形如 t_tenant01_u_xxx)
     * @return 码图 base64 + path
     */
    InviteQrcodeRes inviteQrcode(String inviteCode, String imUserId);
    InviteQrcodeRes inviteQrcode(String yqm,  Long goodsId,  Long storeId);

    /**
     * 生成群分享小程序码
     *
     * <p>与 {@link #inviteQrcode} 同走微信 {@code getwxacode}(appid 终身总量 10 万,
     * 不可循环调用): query = {@code groupId=<群ID>}, 落地页 onLoad 直取 groupId。
     * 群 ID 有效性属 IM 域, 本期不校验。</p>
     *
     * @param groupId 群ID(前端传入)
     * @return 码图 base64 + path
     */
    GroupQrcodeRes groupQrcode(String groupId);
}
