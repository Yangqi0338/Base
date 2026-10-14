package com.newzkl.platform.base.common.core.utils.generator;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 基于日期时间前缀 + 自增序列的编码生成器
 *
 * @author fang
 */
public class DateTimeGenerator extends AtomicLong implements Generator {

    /**
     * 默认序列号补零位数
     */
    private static final int DEFAULT_SEQUENCE_LENGTH = 4;

    private static Integer MODE = 0;

    /**
     * 是否启用短日期业务编码格式
     */
    private final boolean compactDateBusinessCode;

    public DateTimeGenerator() {
        super(0);
        this.compactDateBusinessCode = false;
    }

    public DateTimeGenerator(long initialValue) {
        super(initialValue);
        this.compactDateBusinessCode = false;
    }

    public DateTimeGenerator(long initialValue, Integer mode) {
        super(initialValue);
        this.compactDateBusinessCode = false;
        setMode(mode);
    }

    protected DateTimeGenerator(boolean compactDateBusinessCode) {
        super(0);
        this.compactDateBusinessCode = compactDateBusinessCode;
    }

    /**
     * 创建短日期业务编码生成器
     *
     * @return 两位年份且不含毫秒的日期时间编码生成器
     */
    public static DateTimeGenerator simplateDateBuisnessCode() {
        return new DateTimeGenerator(true);
    }

    public static void setMode(Integer mode) {
        MODE = mode;
    }

    /**
     * 获取当前日期字符串
     */
    private static String getCurrentDate() {
        return DateUtil.date().toString("yyyyMMdd");
    }

    /**
     * 获取当前时间字符串
     */
    private static String getCurrentTime() {
        return DateUtil.date().toString("HHmmss");
    }

    public static String getPrefix() {
        if (MODE == 0) {
            return getCurrentDate() + getCurrentTime();
        } else if (MODE == 1) {
            return getCurrentDate();
        } else if (MODE == 2) {
            return getCurrentTime();
        }
        return "";
    }

    @Override
    public Number nextId(Object entity) {
        return this.incrementAndGet();
    }

    /**
     * 生成带时间戳的UUID（格式：日期 + 时间 + 序列号）
     * 不支持截断。序列号长度非正时按 {@link #DEFAULT_SEQUENCE_LENGTH} 补零
     */
    @Override
    public String nextUUID(Object... entity) {
        int length = DEFAULT_SEQUENCE_LENGTH;
        int specifyLength = getLength(entity);
        if (specifyLength > 0) {
            length = specifyLength;
        }
        String prefix = compactDateBusinessCode
                ? DateUtil.date().toString("yyMMddHHmmss")
                : getPrefix();
        return prefix + String.format("%0" + length + "d", nextId(entity));
    }
}
