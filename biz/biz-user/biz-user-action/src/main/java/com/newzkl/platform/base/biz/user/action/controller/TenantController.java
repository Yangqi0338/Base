package com.newzkl.platform.base.biz.user.action.controller;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.user.action.config.TenantConfig;
import com.newzkl.platform.base.biz.user.domain.service.TenantUserInviteDomain;
import com.newzkl.platform.base.biz.user.model.invite.res.GroupQrcodeRes;
import com.newzkl.platform.base.biz.user.model.invite.res.InviteQrcodeRes;
import com.newzkl.platform.base.biz.user.model.tenant.res.UserTenantRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户-租户
 *
 * <p>当前全局一个租户(不分用户), 租户 id 走配置热刷新</p>
 */
@RestController("imTenantController")
@RequestMapping
@Slf4j
@RequiredArgsConstructor
public class TenantController {

    private final TenantUserInviteDomain tenantUserInviteDomain;

    /**
     * 查询用户所属租户
     *
     * @return 用户所属租户
     */
    @GetMapping("/tenant")
    public PlatformResult<UserTenantRes> userTenant() {
        if (StrUtil.isBlank(TenantConfig.tenant)) {
            throw new PlatformException(BaseErrorCode.EXECUTE, "租户未配置(tenant)");
        }
        UserTenantRes res = new UserTenantRes();
        res.setTenant(TenantConfig.tenant);
        res.setImSwitch(Boolean.TRUE.equals(TenantConfig.imSwitch));
        return PlatformResult.success(res);
    }

    /**
     * 生成邀请小程序码
     *
     * <p>scene = {@code i=<imUserId>}(邀请人 IM 用户ID 进码; 邀请码放不下微信 32 字符限,
     * 仅作海报展示); 扫码落地页解析 scene 得邀请人, 本期不落邀请记录。</p>
     *
     * @param inviteCode 邀请码(海报展示用, 不进码)
     * @param imUserId   邀请人 IM 用户ID(进码, 形如 t_tenant01_u_xxx)
     * @return 码图 base64 + scene
     */
    @GetMapping("/user/invite/qrcode")
    @ApiPending
    @FuncPermission("生成邀请小程序码")
    public PlatformResult<InviteQrcodeRes> qrcode(@RequestParam String inviteCode,
                                                  @RequestParam String imUserId) {
        log.info("生成邀请小程序码, inviteCode={}, imUserId={}", inviteCode, imUserId);
        return PlatformResult.success(tenantUserInviteDomain.inviteQrcode(inviteCode, imUserId));
    }

    /**
     * 生成邀请小程序码
     *
     * <p>scene = {@code i=<imUserId>}(邀请人 IM 用户ID 进码; 邀请码放不下微信 32 字符限,
     * 仅作海报展示); 扫码落地页解析 scene 得邀请人, 本期不落邀请记录。</p>
     *
     * @param yqm 邀请码(海报展示用, 不进码)
     * @return 码图 base64 + scene
     */
    @GetMapping("/user/invite/qrcode1")
    @ApiPending
    @FuncPermission("生成邀请小程序码")
    public PlatformResult<InviteQrcodeRes> qrcode1(@RequestParam String yqm,
                                                   @RequestParam(required = false) Long goodsId,
                                                   @RequestParam(required = false) Long storeId) {
        log.info("生成邀请小程序码, inviteCode={}", yqm);
        return PlatformResult.success(tenantUserInviteDomain.inviteQrcode(yqm, goodsId, storeId));
    }

    /**
     * 群小程序码
     */
    @GetMapping("tenant/group-qrcode")
    @ApiPending
    @FuncPermission("群小程序码")
    public PlatformResult<GroupQrcodeRes> groupQrcode(@RequestParam String groupId) {
        log.info("群小程序码, groupId={}", groupId);
        return PlatformResult.success(tenantUserInviteDomain.groupQrcode(groupId));
    }
}
