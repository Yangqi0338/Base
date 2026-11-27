package com.newzkl.platform.base.biz.user.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.user.domain.adapt.api.WxacodeApi;
import com.newzkl.platform.base.biz.user.domain.service.TenantUserInviteDomain;
import com.newzkl.platform.base.biz.user.model.invite.dto.WxacodeDTO;
import com.newzkl.platform.base.biz.user.model.invite.res.GroupQrcodeRes;
import com.newzkl.platform.base.biz.user.model.invite.res.InviteQrcodeRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 用户邀请领域服务实现
 *
 * <p>query 由前端入参组装(URL 编码); 无落库无事务, 纯出站编排。
 * path ≤128 上限校验在 infra 拼接落地页路径后进行(domain 不感知 page 配置)。</p>
 */
@Slf4j
@Service("tenantUserInviteDomainImpl")
@RequiredArgsConstructor
public class TenantUserInviteDomainImpl implements TenantUserInviteDomain {

    private final WxacodeApi wxacodeApi;

    @Override
    public InviteQrcodeRes inviteQrcode(String inviteCode, String imUserId) {
        if (StrUtil.isBlank(inviteCode)) {
            throw new PlatformException(BaseErrorCode.PARAM, "邀请码不能为空");
        }
        if (StrUtil.isBlank(imUserId)) {
            throw new PlatformException(BaseErrorCode.PARAM, "邀请人IM用户ID不能为空");
        }
        String query = "inviteCode=" + URLEncoder.encode(inviteCode, StandardCharsets.UTF_8)
                + "&imUserId=" + URLEncoder.encode(imUserId, StandardCharsets.UTF_8);
        WxacodeDTO dto = fetchQrcode(query);
        InviteQrcodeRes res = new InviteQrcodeRes();
        res.setPath(dto.getPath());
        res.setImageBase64(Base64.getEncoder().encodeToString(dto.getImage()));
        log.info("生成邀请小程序码, path={}", dto.getPath());
        return res;
    }

    @Override
    public InviteQrcodeRes inviteQrcode(String yqm,  Long goodsId,  Long storeId) {
        if (StrUtil.isBlank(yqm)) {
            throw new PlatformException(BaseErrorCode.PARAM, "邀请码不能为空");
        }
        String query = "yqm=" + URLEncoder.encode(yqm, StandardCharsets.UTF_8);
        if (goodsId != null) {
            query += ("&goodsId=" + goodsId);
        }
        if (storeId != null) {
            query += ("&storeId=" + storeId);
        }
        WxacodeDTO dto = fetchQrcode(query);
        InviteQrcodeRes res = new InviteQrcodeRes();
        res.setPath(dto.getPath());
        res.setImageBase64(Base64.getEncoder().encodeToString(dto.getImage()));
        log.info("生成邀请小程序码, path={}", dto.getPath());
        return res;
    }

    @Override
    public GroupQrcodeRes groupQrcode(String groupId) {
        if (StrUtil.isBlank(groupId)) {
            throw new PlatformException(BaseErrorCode.PARAM, "群ID不能为空");
        }
        String query = "groupId=" + URLEncoder.encode(groupId, StandardCharsets.UTF_8);
        WxacodeDTO dto = fetchQrcode(query);
        GroupQrcodeRes res = new GroupQrcodeRes();
        res.setPath(dto.getPath());
        res.setImageBase64(Base64.getEncoder().encodeToString(dto.getImage()));
        log.info("生成群分享小程序码, groupId={}, path={}", groupId, dto.getPath());
        return res;
    }

    /**
     * 按 query 取码图并做非空校验
     *
     * @param query 页面 query 串(键值已 URL 编码)
     * @return 码图载体
     */
    private WxacodeDTO fetchQrcode(String query) {
        WxacodeDTO dto = wxacodeApi.fetchQrcode(query);
        if (dto == null || dto.getImage() == null || dto.getImage().length == 0) {
            throw new PlatformException(BaseErrorCode.CUSTOM, "小程序码生成失败");
        }
        return dto;
    }
}
