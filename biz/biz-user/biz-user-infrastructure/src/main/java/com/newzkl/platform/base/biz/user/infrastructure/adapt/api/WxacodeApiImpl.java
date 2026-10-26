package com.newzkl.platform.base.biz.user.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.user.domain.adapt.api.WxacodeApi;
import com.newzkl.platform.base.biz.user.infrastructure.gateway.wechatma.WechatMaGateway;
import com.newzkl.platform.base.biz.user.infrastructure.gateway.wechatma.WxMaConfig;
import com.newzkl.platform.base.biz.user.model.invite.dto.WxacodeDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@link WxacodeApi} 的微信侧实现
 *
 * <p>委托 {@code gateway/wechatma} 出站网关; 落地页路径取 {@code WxMaConfig.page}
 * (纯路径, 禁止带查询串), 领域层传入的 query 直接拼接, 拼后做 path ≤128 校验。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WxacodeApiImpl implements WxacodeApi {

    /**
     * getwxacode path 上限(微信硬限, 含落地页路径)
     */
    private static final int PATH_MAX_LENGTH = 128;

    private final WechatMaGateway wechatMaGateway;

    private final WxMaConfig wxMaConfig;

    @Override
    public WxacodeDTO fetchInviteQrcode(String query) {
        String path = StrUtil.isBlank(query) ? wxMaConfig.getPage()
                : wxMaConfig.getPage() + "?" + query;
        if (path.length() > PATH_MAX_LENGTH) {
            throw new PlatformException(BaseErrorCode.PARAM, "path 超过微信128字符上限");
        }
        byte[] image = wechatMaGateway.getWxacode(path);
        WxacodeDTO dto = new WxacodeDTO();
        dto.setImage(image);
        dto.setPath(path);
        return dto;
    }
}
