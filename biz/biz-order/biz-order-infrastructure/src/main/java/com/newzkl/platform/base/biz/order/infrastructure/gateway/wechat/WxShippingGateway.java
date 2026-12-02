package com.newzkl.platform.base.biz.order.infrastructure.gateway.wechat;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.wechat.WxTokenMethod;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.HuiFuProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 微信小程序发货信息管理出站网关
 *
 * <p>只做 HTTP + token: appid/secret 取支付小程序({@link HuiFuProperties}), 遇 40001 强刷 token 重试一次,
 * 返回微信原始 JSON 由调用方解释 errcode。HTTP 异常原样上抛(交 MQ 重试)。</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class WxShippingGateway {

    private static final String API_BASE = "https://api.weixin.qq.com/wxa/sec/order";

    /**
     * 请求超时毫秒数
     */
    private static final int TIMEOUT_MS = 10_000;

    /**
     * 查询订单列表
     *
     * @param body 请求体
     * @return 微信响应
     */
    public JSONObject getOrderList(JSONObject body) {
        return post("/get_order_list", body, false);
    }

    /**
     * 发货信息录入
     *
     * @param body 请求体
     * @return 微信响应
     */
    public JSONObject uploadShippingInfo(JSONObject body) {
        return post("/upload_shipping_info", body, false);
    }

    private JSONObject post(String path, JSONObject body, boolean tokenRefreshed) {
        String token = WxTokenMethod.accessToken(HuiFuProperties.wxAppId, HuiFuProperties.wxAppSecret, tokenRefreshed);
        try (HttpResponse response = HttpRequest.post(API_BASE + path + "?access_token=" + token)
                .body(body.toString())
                .timeout(TIMEOUT_MS)
                .execute()) {
            JSONObject json = JSONUtil.parseObj(response.body());
            if (json.getInt("errcode", 0) == WxTokenMethod.ERRCODE_INVALID_TOKEN && !tokenRefreshed) {
                log.warn("微信 token 失效, 强刷重试 path={}", path);
                return post(path, body, true);
            }
            return json;
        }
    }
}
