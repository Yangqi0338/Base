package com.newzkl.platform.base.common.core.model.exception;

import org.jetbrains.annotations.Contract;

/**
 * 抛出异常
 *
 * <p>默认抛 {@link BusinessException}, 即面向用户的、可提前预知的业务错误;
 * 内部/不可预期错误显式调用 {@code platform*} 方法抛 {@link PlatformException}。</p>
 *
 * <p>无条件的 {@code exception*} / {@code platform*} 返回泛型 {@code T} 并标
 * {@code @Contract("-> fail")}: 可置于 {@code return} 或表达式位置, IDE 流分析视作必然抛出;
 * javac 只认 {@code throw} 语句, 故调用后仍须显式 return</p>
 *
 * @author niu
 */
public class ThrowsException {

    /**
     * 抛业务异常(错误码默认文案)
     *
     * @param errorCode 错误码
     * @param <T>       T 泛型标记
     * @return 无返回, 必定抛出
     */
    @Contract("-> fail")
    public static <T> T exception(ErrorCode errorCode) {
        throw new BusinessException(errorCode);
    }

    /**
     * 抛业务异常(按错误码模板格式化文案)
     *
     * @param errorCode 错误码
     * @param params    模板参数
     * @param <T>       T 泛型标记
     * @return 无返回, 必定抛出
     */
    @Contract("_, _ -> fail")
    public static <T> T exception(ErrorCode errorCode, Object... params) {
        throw new BusinessException(errorCode.getCode(), errorCode.getMessage(params));
    }

    /**
     * 抛业务异常(自定义码与文案)
     *
     * @param code 错误码
     * @param msg  对外文案
     * @param <T>  T 泛型标记
     * @return 无返回, 必定抛出
     */
    @Contract("_, _ -> fail")
    public static <T> T exception(int code, String msg) {
        throw new BusinessException(code, msg);
    }

    /**
     * 抛业务异常(错误码 + 原样文案, 不走模板格式化)
     *
     * @param errorCode 错误码
     * @param msg       对外文案
     */
    public static void exceptionMsg(ErrorCode errorCode, String msg) {
        throw new BusinessException(errorCode.getCode(), msg);
    }

    /**
     * 抛平台异常(内部错误, 对外固定文案)
     *
     * @param errorCode 错误码
     * @param <T>       T 泛型标记
     * @return 无返回, 必定抛出
     */
    @Contract("-> fail")
    public static <T> T platform(ErrorCode errorCode) {
        throw new PlatformException(errorCode);
    }

    /**
     * 抛平台异常(按错误码模板格式化内部明细)
     *
     * @param errorCode 错误码
     * @param params    模板参数
     * @param <T>       T 泛型标记
     * @return 无返回, 必定抛出
     */
    @Contract("_, _ -> fail")
    public static <T> T platform(ErrorCode errorCode, Object... params) {
        throw new PlatformException(errorCode.getCode(), errorCode.getMessage(params));
    }

    /**
     * 抛平台异常(自定义码与内部明细)
     *
     * @param code 错误码
     * @param msg  内部明细, 仅进日志
     * @param <T>  T 泛型标记
     * @return 无返回, 必定抛出
     */
    @Contract("_, _ -> fail")
    public static <T> T platform(int code, String msg) {
        throw new PlatformException(code, msg);
    }

    /**
     * 抛平台异常(错误码 + 原样内部明细, 不走模板格式化)
     *
     * @param errorCode 错误码
     * @param msg       内部明细, 仅进日志
     * @param <T>       T 泛型标记
     * @return 无返回, 必定抛出
     */
    @Contract("_, _ -> fail")
    public static <T> T platformMsg(ErrorCode errorCode, String msg) {
        throw new PlatformException(errorCode.getCode(), msg);
    }

    // ========== 格式化方法 ==========

    /**
     * 将错误编号对应的消息使用 params 进行格式化
     *
     * @param code           错误编号
     * @param messagePattern 消息模版
     * @param params         参数
     * @return 格式化后的提示
     */
    public static String doFormat(int code, String messagePattern, Object... params) {
        StringBuilder sbuf = new StringBuilder(messagePattern.length() + 50);
        int i = 0;
        int j;
        int l;
        for (l = 0; l < params.length; l++) {
            j = messagePattern.indexOf("{}", i);
            if (j == -1) {
                if (i == 0) {
                    return messagePattern;
                } else {
                    sbuf.append(messagePattern.substring(i));
                    return sbuf.toString();
                }
            } else {
                sbuf.append(messagePattern, i, j);
                sbuf.append(params[l]);
                i = j + 2;
            }
        }
        sbuf.append(messagePattern.substring(i));
        return sbuf.toString();
    }
// ======================== 新增：空值校验方法 ========================

    /**
     * 校验对象是否为 null, 文案由调用方给全
     *
     * @param obj       待校验对象（如参数、查询结果）
     * @param errorCode 异常错误码
     * @param message   完整对外文案
     */
    public static void isNull(Object obj, ErrorCode errorCode, String message) {
        if (obj == null) {
            throw new BusinessException(errorCode.getCode(), message);
        }
    }

    /**
     * 重载：校验对象是否为 null，默认使用“参数异常”错误码
     *
     * @param obj     待校验参数
     * @param message 完整对外文案
     */
    public static void isNull(Object obj, String message) {
        isNull(obj, BaseErrorCode.PARAM, message);
    }

    /**
     * 校验字符串是否为 null 或空串（trim 后），默认使用“参数异常”错误码
     *
     * @param str     待校验字符串（如“配置键”“分组名称”）
     * @param message 完整对外文案
     */
    public static void isBlank(String str, String message) {
        if (str == null || str.trim().isEmpty()) {
            throw new BusinessException(BaseErrorCode.PARAM.getCode(), message);
        }
    }


    // ======================== 新增：布尔断言方法 ========================

    /**
     * 条件为 true 时抛异常（适用于“必须不满足某种条件”的场景）
     *
     * @param condition 待校验条件（如“获取锁成功”“更新行数>0”）
     * @param errorCode 异常错误码
     * @param msg       异常消息（说明条件不满足的原因）
     */
    public static void isTrue(boolean condition, ErrorCode errorCode, String msg) {
        isTrue(condition, errorCode, (Object) msg);
    }

    /**
     * 条件为 true 时抛异常(按错误码模板格式化文案)
     *
     * @param condition 待校验条件
     * @param errorCode 异常错误码
     * @param params    模板参数
     */
    public static void isTrue(boolean condition, ErrorCode errorCode, Object... params) {
        if (condition) {
            exception(errorCode, params);
        }
    }

    /**
     * 条件为 true 时抛异常(错误码默认文案)
     *
     * @param condition 待校验条件
     * @param errorCode 异常错误码
     */
    public static void isTrue(boolean condition, ErrorCode errorCode) {
        if (condition) {
            exception(errorCode);
        }
    }

    /**
     * 条件为 true 时抛异常(自定义码 + 原样文案)
     *
     * @param condition 待校验条件
     * @param code      错误码
     * @param msg       完整对外文案
     */
    public static void isTrue(boolean condition, int code, String msg) {
        if (condition) {
            throw new BusinessException(code, msg);
        }
    }

    /**
     * 重载：条件为 true 时抛异常，默认使用“操作失败”错误码
     *
     * @param condition 待校验条件
     * @param msg       操作失败的原因（如“更新配置失败”“删除模板失败”）
     */
    public static void isTrue(boolean condition, String msg) {
        isTrue(condition, BaseErrorCode.EXECUTE, msg);
    }

    /**
     * 条件为 false 时抛异常（适用于“必须满足某种条件”的场景）
     *
     * @param condition 待校验条件
     * @param errorCode 异常错误码
     * @param msg       异常消息
     */
    public static void isFalse(boolean condition, ErrorCode errorCode, String msg) {
        isFalse(condition, errorCode, (Object) msg);
    }

    /**
     * 条件为 false 时抛异常(按错误码模板格式化文案)
     *
     * @param condition 待校验条件
     * @param errorCode 异常错误码
     * @param params    模板参数
     */
    public static void isFalse(boolean condition, ErrorCode errorCode, Object... params) {
        if (!condition) {
            exception(errorCode, params);
        }
    }

    /**
     * 条件为 false 时抛异常(错误码默认文案)
     *
     * @param condition 待校验条件
     * @param errorCode 异常错误码
     */
    public static void isFalse(boolean condition, ErrorCode errorCode) {
        if (!condition) {
            exception(errorCode);
        }
    }

    /**
     * 条件为 false 时抛异常(自定义码 + 原样文案)
     *
     * @param condition 待校验条件
     * @param code      错误码
     * @param msg       完整对外文案
     */
    public static void isFalse(boolean condition, int code, String msg) {
        if (!condition) {
            throw new BusinessException(code, msg);
        }
    }

    /**
     * 重载：条件为 false 时抛异常，默认使用“记录已存在”错误码
     *
     * @param condition 待校验条件
     * @param msg       异常消息（如“配置键在当前环境中已存在”）
     */
    public static void isFalse(boolean condition, String msg) {
        isFalse(condition, BaseErrorCode.EXIST_DATA, msg);
    }
}
