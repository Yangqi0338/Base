package com.newzkl.platform.base.biz.market.domain.market.support;

import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.random.PropertiesRandomGenerator;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.List;

/**
 * 兑换码券码生成器
 *
 * <p>16 位大写字母与数字组合, 字符集排除易混淆的 0/O/1/I/L; 使用安全随机数,
 * 不做连续编号、时间戳或企业信息编码</p>
 */
@Configuration
@ConfigurationProperties(prefix = "generator.redemption")
public class RedemptionCodeGenerator extends PropertiesRandomGenerator {

    /**
     * 券码字符集: A-Z 去掉 O/I/L, 数字 2-9
     */
    public String CHARSET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    /**
     * 券码长度
     */
    public int CODE_LENGTH = 16;

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 生成一个券码
     *
     * @return 16 位券码
     */
    public String generate() {
        char[] code = new char[CODE_LENGTH];
        char[] charArray = CHARSET.toCharArray();
        for (int i = 0; i < CODE_LENGTH; i++) {
            code[i] = charArray[RANDOM.nextInt(CHARSET.length())];
        }
        return new String(code);
    }

    @Override
    public List<String> getDataList() {
        return List.of();
    }

    @Override
    public String nextUUID(Object... entity) {
        return generate();
    }

    @PostConstruct
    public void init(){
        BusinessCodeUtil.addSequence(BusinessType.CDK, this);
    }
}
