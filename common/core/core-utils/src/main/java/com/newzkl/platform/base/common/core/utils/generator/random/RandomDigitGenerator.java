package com.newzkl.platform.base.common.core.utils.generator.random;

import com.newzkl.platform.base.common.core.utils.generator.Generator;

import java.security.SecureRandom;

/**
 * 随机数字编码生成器
 *
 * @author KC
 */
public class RandomDigitGenerator implements Generator {

    private static final int DEFAULT_LENGTH = 6;

    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public Number nextId(Object entity) {
        return RANDOM.nextInt(1_000_000);
    }

    @Override
    public String nextUUID(Object... entity) {
        int length = getLength(entity);
        if (length <= 0) {
            length = DEFAULT_LENGTH;
        }

        StringBuilder code = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
    }
}
