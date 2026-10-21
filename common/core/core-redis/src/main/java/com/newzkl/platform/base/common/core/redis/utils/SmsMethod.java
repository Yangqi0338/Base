package com.newzkl.platform.base.common.core.redis.utils;

import cn.hutool.core.lang.Opt;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.enums.SmsEnum;
import com.newzkl.platform.base.common.core.sms.CodeReq;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;

import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.model.req.VerificationCodeReq;
import com.newzkl.platform.base.common.core.sms.SmsConfig;
import com.newzkl.platform.base.common.core.utils.common.PatternUtil;
import com.newzkl.platform.base.common.ddd.model.properties.UserProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;

import static com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder.isProd;


/**
 * 带持久化的短信工具类
 *
 * <p>验证码以 String + TTL 存储({@link RedisEnum.Key#SMS_CODE}), 默认 5 分钟过期;
 * 校验成功后立即删除, 保证一次性使用, 防重放; 发送限流按 手机号 + 客户端 IP 两个维度,
 * 阈值见 {@link SmsConfig}, 仅生产环境生效(与既有限流口径一致)</p>
 */
@Component("smsRedisMethod")
@Slf4j
public class SmsMethod extends com.newzkl.platform.base.common.core.sms.SmsMethod {

    /**
     * IP 分钟限流窗口(秒)
     */
    private static final long IP_MINUTE_WINDOW_SECONDS = 60L;

    /**
     * IP 小时限流窗口(秒)
     */
    private static final long IP_HOUR_WINDOW_SECONDS = 3600L;

    /**
     * 验证码 Redis key
     *
     * @param type  短信类型
     * @param phone 手机号
     * @return Redis key
     */
    static String codeKey(SmsEnum.Type type, String phone) {
        return RedisEnum.Key.SMS_CODE.getCode(type, phone);
    }

    /**
     * IP 分钟限流 Redis key
     *
     * @param ip 客户端 IP
     * @return Redis key
     */
    static String ipMinuteKey(String ip) {
        return RedisEnum.Key.SMS_SEND_COUNT_IP_MINUTE.getCode(ip);
    }

    /**
     * IP 小时限流 Redis key
     *
     * @param ip 客户端 IP
     * @return Redis key
     */
    static String ipHourKey(String ip) {
        return RedisEnum.Key.SMS_SEND_COUNT_IP_HOUR.getCode(ip);
    }

    /**
     * 发送验证短信
     * @ext 随机生成验证码，带 TTL 存入Redis，并更新发送计数
     * @param codeReq 短信发送请求（含手机号、短信类型、客户端IP等）
     * @return 发送结果
     */
    public static PlatformResult<Object> sendNotifyCode(CodeReq codeReq) {
        String phone = codeReq.getPhone();
        String ip = codeReq.getIp();
        // 检查是否超过发送限制 (手机号 + IP 双维度)
        PlatformResult<Integer[]> checked = checkSendCount(phone, ip);
        if (!checked.isSuccess()) {
            return PlatformResult.fail(checked.getMessage());
        }
        String code = RandomUtil.randomNumbers(6);
        codeReq.setParams(Collections.singletonList(code));
        // 发送验证码
        boolean sendState = sendCode(codeReq);
        if (sendState) {
            SmsEnum.Type type = codeReq.getType();
            if (checkCode(type, "")) {
                // 存入Redis, 带过期时间, 过期即失效
                RedisUtil.set(codeKey(type, phone), code, SmsConfig.codeExpireSeconds);
            }
        } else {
            return PlatformResult.fail("短信发送失败");
        }
        // 发送限制递增
        alterSendCount(phone, checked.getData(), ip);
        return PlatformResult.success();
    }

    public static boolean checkCode(SmsEnum.Type type, String code){
        // 消息类型为验证码且未通过全局通行码校验
        return type.getSignType() == 1 && !UserProperties.isPassSmsCode(code);
    }

    /**
     * 校验短信验证码
     * @ext 从Redis读取后与请求中的验证码比对; 命中后立即删除, 一次性使用
     * @param req 验证码校验请求（含手机号、验证码、类型）
     * @return 验证码匹配返回 true
     */
    public static boolean verificationCode(VerificationCodeReq req) {
        if (checkCode(req.getType(), req.getCode())) {
            if (!PatternUtil.isChinaPhone(req.getPhone())) {
                return false;
            }
            String key = codeKey(req.getType(), req.getPhone());
            String sendCode = RedisUtil.get(key);
            if (sendCode == null || !req.getCode().equals(sendCode)) {
                return false;
            }
            // 校验通过即失效, 防止同一验证码重放
            RedisUtil.del(key);
            return true;
        }
        return true;
    }

    /**
     * 检查手机号与客户端IP在当前时间窗口内的短信发送次数是否超限
     *
     * @param mobile 手机号
     * @param ip     客户端IP, 可为空(为空时跳过IP维度)
     * @return 成功时 data 包含 [分钟计数, 小时计数]；超限时返回失败
     */
    public static PlatformResult<Integer[]> checkSendCount(String mobile, String ip) {
        // 初始化计数，dev环境默认0（跳过限制），非dev环境从Redis读取
        Integer minuteCount = 0;
        Integer hourCount = 0;

        // 非dev环境才执行次数限制检查
        if (isProd()) {
            // 检查分钟限制（1分钟1条）
            minuteCount = RedisUtil.hGet(RedisEnum.Key.SMS_SEND_COUNT_MINUTE.getCode(), mobile);
            minuteCount = Opt.ofNullable(minuteCount).orElse(0);
            if (minuteCount >= SmsConfig.codeMinuteLimit) {
                return PlatformResult.fail("发送过于频繁，请稍后再试");
            }

            // 检查小时限制（1小时5条）
            hourCount = RedisUtil.hGet(RedisEnum.Key.SMS_SEND_COUNT_HOUR.getCode(), mobile);
            hourCount = Opt.ofNullable(hourCount).orElse(0);
            if (hourCount >= SmsConfig.codeHourLimit) {
                return PlatformResult.fail("发送次数已达上限，请稍后再试");
            }

            // IP 维度限流: 防止换手机号刷短信
            PlatformResult<Void> ipChecked = checkIpSendCount(ip);
            if (!ipChecked.isSuccess()) {
                return PlatformResult.fail(ipChecked.getMessage());
            }
        }

        // 无论是否dev环境，都构造计数数组并返回，保证后续逻辑能拿到统一格式的结果
        Integer[] counts = {minuteCount, hourCount};
        return PlatformResult.success(counts);
    }

    /**
     * 检查客户端IP的分钟/小时发送次数是否超限
     *
     * @param ip 客户端IP, 空则跳过
     * @return 校验结果
     */
    private static PlatformResult<Void> checkIpSendCount(String ip) {
        if (StrUtil.isBlank(ip)) {
            return PlatformResult.success();
        }
        long minuteCount = RedisUtil.numGet(ipMinuteKey(ip));
        if (minuteCount >= SmsConfig.ipMinuteLimit) {
            return PlatformResult.fail("发送过于频繁，请稍后再试");
        }
        long hourCount = RedisUtil.numGet(ipHourKey(ip));
        if (hourCount >= SmsConfig.ipHourLimit) {
            return PlatformResult.fail("发送次数已达上限，请稍后再试");
        }
        return PlatformResult.success();
    }

    /**
     * 发送成功后递增手机号与客户端IP的发送计数，并刷新过期时间
     *
     * @param mobile 手机号
     * @param counts 当前计数数组 [分钟计数, 小时计数]
     * @param ip     客户端IP, 空则不累计IP维度
     */
    public static void alterSendCount(String mobile, Integer[] counts, String ip) {
        // 使用统一的Hash key管理所有手机号的限制信息
        String minuteHashKey = RedisEnum.Key.SMS_SEND_COUNT_MINUTE.getCode();
        String hourHashKey = RedisEnum.Key.SMS_SEND_COUNT_HOUR.getCode();

        // 检查分钟限制（1分钟1条）
        RedisUtil.hSet(minuteHashKey, mobile, counts[0] + 1);
        RedisUtil.hSet(hourHashKey, mobile, counts[1] + 1);

        // 设置过期时间
        RedisUtil.expire(minuteHashKey, 120); // 2分钟过期
        RedisUtil.expire(hourHashKey, 7200);  // 2小时过期

        // IP 维度计数仅生产生效, 与限流校验口径一致
        if (isProd() && StrUtil.isNotBlank(ip)) {
            incrIpSendCount(ipMinuteKey(ip), IP_MINUTE_WINDOW_SECONDS);
            incrIpSendCount(ipHourKey(ip), IP_HOUR_WINDOW_SECONDS);
        }
    }

    /**
     * IP 维度计数自增, 首次写入时设置窗口过期时间
     *
     * @param key        Redis key
     * @param ttlSeconds 窗口秒数
     */
    private static void incrIpSendCount(String key, long ttlSeconds) {
        long count = RedisUtil.incrBy(key);
        if (count == 1) {
            RedisUtil.expire(key, ttlSeconds);
        }
    }
}
