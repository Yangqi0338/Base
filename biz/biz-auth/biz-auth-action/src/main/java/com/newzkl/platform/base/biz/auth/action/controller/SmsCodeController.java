package com.newzkl.platform.base.biz.auth.action.controller;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.redis.utils.SmsMethod;
import com.newzkl.platform.base.common.core.sms.CodeReq;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 短信验证码控制器
 *
 * @author KC
 */
@Slf4j
@RestController
@RequestMapping("/code")
public class SmsCodeController {

    /**
     * 透传代理的真实客户端 IP 请求头
     */
    private static final String HEADER_X_FORWARDED_FOR = "X-Forwarded-For";

    /**
     * Nginx 等反向代理写入的真实客户端 IP 请求头
     */
    private static final String HEADER_X_REAL_IP = "X-Real-IP";

    /**
     * 未知 IP 占位
     */
    private static final String UNKNOWN = "unknown";

    /**
     * 获取短信验证码
     *
     * @param codeReq 短信入参
     * @param request HTTP 请求, 用于解析客户端 IP 做发送限流
     * @return 发送结果
     */
    @PostMapping("/getVerificationCode")
    public PlatformResult<Object> getVerificationCode(@RequestBody CodeReq codeReq, HttpServletRequest request) {
        // IP 由服务端解析, 覆盖客户端传值, 避免伪造限流键
        codeReq.setIp(clientIp(request));
        return SmsMethod.sendNotifyCode(codeReq);
    }

    /**
     * 解析客户端真实 IP
     *
     * @param request HTTP 请求
     * @return 客户端 IP, 解析不到返回空串
     */
    private static String clientIp(HttpServletRequest request) {
        String ip = request.getHeader(HEADER_X_FORWARDED_FOR);
        if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader(HEADER_X_REAL_IP);
        }
        if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (StrUtil.isBlank(ip)) {
            return "";
        }
        // 多级代理时 X-Forwarded-For 为逗号分隔列表, 首个即客户端真实 IP
        return StrUtil.split(ip, ',').get(0).trim();
    }

//    /**
//     * 供应商退货地址通知 TODO 理应在退货单通过后通知供应商
//     *
//     * @param sendVerificationCode 手机号集合
//     * @return 操作结果
//     */
//    @PostMapping("/sendVerificationCode")
//    public PlatformResult<Void> sendVerificationCode(@RequestBody SendVerificationCode sendVerificationCode) {
//        for (String s : sendVerificationCode.getPhone()) {
//            CodeReq codeReq = new CodeReq();
//            codeReq.setPhone(s);
//            codeReq.setType(SmsEnum.Type.SUPPLIER_REFUND_ADDRESS);
//            SmsMethod.sendCode(codeReq);
//        }
//        return PlatformResult.success();
//    }
}
