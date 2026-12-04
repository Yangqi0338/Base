package com.newzkl.platform.base.biz.finance.action.controller;

import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.XpayRechargeService;
import com.newzkl.platform.base.biz.finance.model.purse.req.VirtualRechargeOrderReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualGoodsRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualPayParamsRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.XpayProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * 微信虚拟支付充值控制器
 *
 * <p>小程序商户余额充值: 档位查询、下单 (wx.requestVirtualPayment 直传参数)、道具发货回调;
 * 回调接口不做鉴权 (微信直连), 支付真伪由服务端 /xpay/query_order 反查核验保证</p>
 *
 * @author noah
 */
@Slf4j
@RestController
@RequestMapping("/xpay")
@RequiredArgsConstructor
public class XpayController {

    /**
     * 虚拟支付充值编排
     */
    private final XpayRechargeService xpayRechargeService;

    /**
     * 查询可用充值档位
     *
     * <p>金额只信配置, 未开启虚拟支付时档位为空, 前端隐藏充值入口</p>
     *
     * @return 档位列表
     */
    @GetMapping("/goods")
    public PlatformResult<List<VirtualGoodsRes>> goods() {
        return PlatformResult.success(xpayRechargeService.goods());
    }

    /**
     * 创建虚拟支付充值单
     *
     * <p>充值目标为当前登录账号, 科目固定会员余额; 返回参数原样传给
     * {@code wx.requestVirtualPayment}, signData 以 string 整体传入不得改动</p>
     *
     * @param req 商品 ID、wx.login 临时凭证与幂等键
     * @return wx.requestVirtualPayment 直传参数
     */
    @PostMapping("/order")
    public PlatformResult<VirtualPayParamsRes> order(@Validated @RequestBody VirtualRechargeOrderReq req) {
        return PlatformResult.success(xpayRechargeService.createOrder(req));
    }

    /**
     * 道具发货通知回调 (xpay_goods_deliver_notify)
     *
     * <p>微信侧明文推送, 应答格式 {@code {"ErrCode":0,"ErrMsg":"success"}},
     * 应答错误或非 0 时微信重试 (最多 15 次)</p>
     *
     * @param request 回调请求
     * @return 微信要求的 JSON 应答串
     * @throws IOException 读取请求体失败
     */
    @PostMapping("/deliverNotify")
    @ApiPending
    public String deliverNotify(HttpServletRequest request) throws IOException {
        String body = readBody(request);
        try {
            xpayRechargeService.handleDeliverNotify(body);
            return ack(0, "success");
        } catch (Exception e) {
            log.error("虚拟支付发货通知处理失败: {}", e.getMessage());
            return ack(1, e.getMessage());
        }
    }

    /**
     * 消息推送 URL 验证 (微信后台配置回调地址时触发)
     *
     * <p>signature = sha1(token, timestamp, nonce 字典序拼接), 校验通过原样返回 echostr;
     * 未配置 token 时不予通过</p>
     *
     * @param signature 微信加密签名
     * @param timestamp 时间戳
     * @param nonce     随机数
     * @param echostr   随机串, 验证通过须原样返回
     * @return 验证通过返回 echostr, 否则空串
     */
    @GetMapping("/deliverNotify")
    @ApiPending
    public String deliverNotifyVerify(@RequestParam(required = false) String signature,
                                      @RequestParam(required = false) String timestamp,
                                      @RequestParam(required = false) String nonce,
                                      @RequestParam(required = false) String echostr) {
        String token = XpayProperties.token;
        if (token == null || token.isBlank() || signature == null || echostr == null) {
            return "";
        }
        String expected = DigestUtil.sha1Hex(tokenSignatureSource(token, timestamp, nonce));
        return expected.equals(signature) ? echostr : "";
    }

    /**
     * 字典序拼接后取 sha1 的输入串
     *
     * @param parts 参与 token 签名的参数
     * @return 排序后拼接串
     */
    private static String tokenSignatureSource(String... parts) {
        return Arrays.stream(parts)
                .sorted()
                .reduce("", String::concat);
    }

    /**
     * 组装微信推送应答 JSON 串
     *
     * @param errCode 0 成功, 非 0 失败 (触发微信重试)
     * @param errMsg  原因描述
     * @return JSON 应答串
     */
    private static String ack(int errCode, String errMsg) {
        return JSONUtil.createObj()
                .set("ErrCode", errCode)
                .set("ErrMsg", errMsg)
                .toString();
    }

    /**
     * 读取回调请求体
     *
     * @param request 回调请求
     * @return 请求体串
     * @throws IOException 读取失败
     */
    private static String readBody(HttpServletRequest request) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(request.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }
        return builder.toString();
    }
}
