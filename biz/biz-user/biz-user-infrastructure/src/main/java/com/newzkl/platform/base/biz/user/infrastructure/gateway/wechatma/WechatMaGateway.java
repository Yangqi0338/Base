package com.newzkl.platform.base.biz.user.infrastructure.gateway.wechatma;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.wechat.WxTokenMethod;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 微信小程序出站网关
 *
 * <p>access_token 统一经 core-wechat {@code WxTokenMethod} 获取; 码图走 {@code getwxacode}(path 128 字符带 query, 前端 onLoad
 * 直取参数), 按响应 Content-Type 分流(成功 image/jpeg 二进制, 失败 JSON errcode/errmsg;
 * appid 终身 10 万额度用尽时微信返回非零 errcode, 同样落此分支抛业务异常)。HTTP 用 hutool
 * (码图为二进制响应需 Content-Type 分流, 非本仓 Forest JSON 先例场景)。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WechatMaGateway {

    private static final String API_BASE = "https://api.weixin.qq.com";

    private final WxMaConfig config;

    /**
     * 取小程序码(getwxacode, path ≤128 字符可带 query)
     *
     * @param path 页面路径含 query(如 pages/home/index?inviteCode=xx)
     * @return 码图二进制(jpeg)
     */
    public byte[] getWxacode(String path) {
        return getWxacode(path, false);
    }

    private byte[] getWxacode(String path, boolean tokenRefreshed) {
        WxacodeReq req = new WxacodeReq(path, config.getEnvVersion(),
                config.isCheckPath(), config.getWidth());
        String token = WxTokenMethod.accessToken(config.getAppId(), config.getSecret(), tokenRefreshed);
        String url = API_BASE + "/wxa/getwxacode?access_token=" + token;
        try (HttpResponse resp = HttpRequest.post(url)
                .body(JSONUtil.toJsonStr(req))
                .execute()) {
            String contentType = resp.header("Content-Type");
            if (contentType != null && contentType.contains("image")) {
                return resp.bodyBytes();
            }
            JSONObject json = JSONUtil.parseObj(resp.body());
            int errcode = json.getInt("errcode", 0);
            String errmsg = json.getStr("errmsg");
            log.warn("getwxacode 失败, path={}, errcode={}, errmsg={}", path, errcode, errmsg);
            if (errcode == WxTokenMethod.ERRCODE_INVALID_TOKEN && !tokenRefreshed) {
                return getWxacode(path, true);
            }
            throw new PlatformException(BaseErrorCode.CUSTOM, "小程序码生成失败: " + errcode);
        }
    }

    /**
     * getwxacode 请求体(snake_case 组件名即 JSON 键名)
     */
    record WxacodeReq(String path, String env_version, boolean check_path, Integer width) {
    }
}
