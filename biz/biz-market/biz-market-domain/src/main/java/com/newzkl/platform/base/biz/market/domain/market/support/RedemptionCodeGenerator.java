package com.newzkl.platform.base.biz.market.domain.market.support;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * 兑换码券码生成器
 *
 * <p>16 位大写字母与数字组合, 字符集排除易混淆的 0/O/1/I/L; 使用安全随机数,
 * 不做连续编号、时间戳或企业信息编码</p>
 */
@Component
public class RedemptionCodeGenerator {

    /**
     * 券码字符集: A-Z 去掉 O/I/L, 数字 2-9
     */
    private static final char[] CHARSET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();

    /**
     * 券码长度
     */
    private static final int CODE_LENGTH = 16;

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 生成一个券码
     *
     * @return 16 位券码
     */
    public String generate() {
        char[] code = new char[CODE_LENGTH];
        for (int i = 0; i < CODE_LENGTH; i++) {
            code[i] = CHARSET[RANDOM.nextInt(CHARSET.length)];
        }
        return new String(code);
    }
}
