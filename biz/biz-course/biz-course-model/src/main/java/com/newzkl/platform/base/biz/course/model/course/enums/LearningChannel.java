package com.newzkl.platform.base.biz.course.model.course.enums;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 学习内容可见渠道枚举
 *
 * <p>course.channels 列以枚举名逗号分隔存储(如 {@code SUPPLIER,CONSUMER}),
 * 经 {@link #encode} / {@link #decode} 与列值互转; 空串视为仅平台内部可见。</p>
 *
 * @author noah
 */
@Getter
@AllArgsConstructor
public enum LearningChannel implements IEnum<Integer> {

    /**
     * 供应商端
     */
    SUPPLIER(1, "供应商端"),

    /**
     * 渠道商端
     */
    CHANNEL(2, "渠道商端"),

    /**
     * 消费者端
     */
    CONSUMER(3, "消费者端"),
    ;

    private final Integer code;
    private final String value;

    /**
     * 渠道集合转列存储值
     *
     * @param channels 渠道集合, 空集合返回 null
     * @return 枚举 code 逗号分隔串
     */
    public static String encode(List<LearningChannel> channels) {
        if (channels == null || channels.isEmpty()) {
            return null;
        }
        return channels.stream()
                .map(channel -> channel.getCode().toString())
                .collect(Collectors.joining(StrUtil.COMMA));
    }

    /**
     * 列存储值转渠道集合
     *
     * @param encoded 枚举 code 逗号分隔串, 空串返回空集合; 未知名静默忽略
     * @return 渠道集合, 恒非 null
     */
    public static List<LearningChannel> decode(String encoded) {
        if (StrUtil.isBlank(encoded)) {
            return List.of();
        }
        return Stream.of(encoded.split(StrUtil.COMMA))
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .map(codeStr -> {
                    try {
                        Integer code = Integer.parseInt(codeStr);
                        return Arrays.stream(values())
                                .filter(channel -> channel.getCode().equals(code))
                                .findFirst()
                                .orElse(null);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举, 无匹配返回 null
     */
    public static LearningChannel getByCode(Integer code) {
        return Stream.of(values())
                .filter(channel -> channel.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
