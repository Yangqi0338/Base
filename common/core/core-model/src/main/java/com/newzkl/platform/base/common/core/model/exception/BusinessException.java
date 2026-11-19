package com.newzkl.platform.base.common.core.model.exception;

import cn.hutool.core.util.StrUtil;
import lombok.Getter;

/**
 * 业务异常
 *
 * <p>可提前预知的业务错误, 如入参非法、数据缺失、状态不符、越权等; message 对外展示,
 * 全局处理器以 warn 级别记录并打印抛出点, 不输出堆栈。</p>
 *
 * @author KC
 */
@Getter
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * 业务错误码
     */
    private final Integer code;

    /**
     * 以自定义码与对外文案构造
     *
     * @param code    业务错误码
     * @param message 对外文案
     */
    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 以错误码枚举构造
     *
     * @param errorCode 错误码
     */
    public BusinessException(ErrorCode errorCode) {
        this(errorCode.getCode(), errorCode.getMessage());
    }

    /**
     * 以错误码枚举与自定义对外文案构造
     *
     * @param errorCode 错误码
     * @param msg       对外文案
     */
    public BusinessException(ErrorCode errorCode, String msg) {
        this(errorCode.getCode(), msg);
    }

    /**
     * 以错误码枚举与自定义对外文案构造
     *
     * @param errorCode 错误码
     * @param msg       对外文案
     */
    public BusinessException(ErrorCode errorCode, String msg, Object...args) {
        this(errorCode.getCode(), StrUtil.format(msg, args));
    }

    /**
     * 判断异常码是否与给定错误码一致
     *
     * @param code 错误码
     * @return 一致返回 true
     */
    public boolean equalsCode(ErrorCode code) {
        return code != null && this.code != null && this.code.equals(code.getCode());
    }
}
