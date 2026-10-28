package com.newzkl.platform.base.common.core.utils.generator;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 基于日期时间前缀 + 自增序列的编码生成器
 *
 * <p>日期时间格式可指定; 未指定时按 {@link #MODE} 取默认格式。
 * 序列号在时间前缀变化时归零, 超出指定位数时拒绝生成, 避免编码长度漂移。</p>
 *
 * @author fang
 */
public class DateTimeGenerator extends AtomicLong implements Generator {

    /**
     * 默认序列号补零位数
     */
    private static final int DEFAULT_SEQUENCE_LENGTH = 4;

    /**
     * 紧凑日期业务编码格式
     */
    private static final String COMPACT_DATE_PATTERN = "yyMMddHHmmss";

    private static Integer MODE = 0;

    /**
     * 日期时间格式; null 表示按 {@link #MODE} 取默认日期时间
     */
    private final String dateFormat;

    /**
     * 默认序列号位数
     */
    private final int defaultSequenceLength;

    /**
     * 上一次生成使用的时间前缀; 变更时序列归零
     */
    private String lastPrefix;

    /**
     * 序列归零与取号的并发保护
     */
    private final Object sequenceLock = new Object();

    public DateTimeGenerator() {
        this(0, null, DEFAULT_SEQUENCE_LENGTH);
    }

    public DateTimeGenerator(long initialValue) {
        this(initialValue, null, DEFAULT_SEQUENCE_LENGTH);
    }

    public DateTimeGenerator(long initialValue, Integer mode) {
        this(initialValue, null, DEFAULT_SEQUENCE_LENGTH);
        setMode(mode);
    }

    /**
     * 创建指定日期时间格式的编码生成器
     *
     * @param dateFormat 日期时间格式, 如 {@code yyMMddHHmm}
     */
    public DateTimeGenerator(String dateFormat) {
        this(0, dateFormat, DEFAULT_SEQUENCE_LENGTH);
    }

    /**
     * 创建指定日期时间格式与默认序列号位数的编码生成器
     *
     * @param dateFormat            日期时间格式
     * @param defaultSequenceLength 默认序列号位数, 非正时取 {@link #DEFAULT_SEQUENCE_LENGTH}
     */
    public DateTimeGenerator(String dateFormat, int defaultSequenceLength) {
        this(0, dateFormat, defaultSequenceLength);
    }

    protected DateTimeGenerator(boolean compactDateBusinessCode) {
        this(0, compactDateBusinessCode ? COMPACT_DATE_PATTERN : null, DEFAULT_SEQUENCE_LENGTH);
    }

    private DateTimeGenerator(long initialValue, String dateFormat, int defaultSequenceLength) {
        super(initialValue);
        this.dateFormat = StrUtil.isBlank(dateFormat) ? null : dateFormat;
        this.defaultSequenceLength = defaultSequenceLength > 0 ? defaultSequenceLength : DEFAULT_SEQUENCE_LENGTH;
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
        int length = defaultSequenceLength;
        int specifyLength = getLength(entity);
        if (specifyLength > 0) {
            length = specifyLength;
        }
        synchronized (sequenceLock) {
            String prefix = dateFormat == null
                    ? getPrefix()
                    : DateUtil.date().toString(dateFormat);
            if (lastPrefix != null && !prefix.equals(lastPrefix)) {
                set(0);
            }
            lastPrefix = prefix;
            long sequence = nextId(entity).longValue();
            long capacity = (long) Math.pow(10, length);
            if (sequence >= capacity) {
                throw new IllegalStateException("日期编码序列号超出 " + length + " 位容量, prefix=" + prefix);
            }
            return prefix + String.format("%0" + length + "d", sequence);
        }
    }
}
