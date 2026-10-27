package com.newzkl.platform.base.common.ddd.action.config;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.thoughtworks.qdox.model.JavaClass;
import com.thoughtworks.qdox.model.JavaField;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.util.ClassUtils;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * 全局异常处理器
 *
 * <p>参数校验异常统一由此转 HTTP 响应, 并经 QDox 解析被校验类字段的 javadoc 首行,
 * 拼成 "[字段业务名]默认文案"(如 "[所属课程ID]不能为null"), 使各 Req 字段免于手写 message。</p>
 *
 * @author fang
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * javadoc 首行截断符 — 逗号/句号/换行
     */
    private static final char[] JAVADOC_HEAD_STOPS = {',', '，', '。', '\n', ';', '；'};

    /**
     * 平台异常对外固定文案, 内部明细只进日志
     */
    private static final String PLATFORM_ERROR_MESSAGE = "网络繁忙，请重试或联系客服";

    /**
     * 兜底异常对外固定文案
     */
    private static final String UNKNOWN_ERROR_MESSAGE = "未知错误，请重试或联系客服";

    /**
     * 平台异常 — 内部/不可预期错误, error 级别带堆栈, 对外固定文案
     *
     * @param e 平台异常
     * @return 失败响应
     */
    @ExceptionHandler(PlatformException.class)
    public PlatformResult<?> handlePlatformException(PlatformException e) {
        log.error("平台异常: code={}, detail={}", e.getCode(), e.getMessage(), e);
        Integer code = parseBusinessCode(e.getCode());
        if (code == null) {
            /* 非数字业务码: 外层 code 用自定义码, 原码透传到 data, 避免 fail(String,String) 误配泛型重载 */
            return PlatformResult.restResult(BaseErrorCode.CUSTOM.getCode(), PLATFORM_ERROR_MESSAGE, e.getCode(), Boolean.FALSE);
        }
        return PlatformResult.fail(code, PLATFORM_ERROR_MESSAGE);
    }

    /**
     * 解析业务错误码
     *
     * <p>{@link PlatformException#getCode()} 为字符串, 直接传给 {@code PlatformResult.fail}
     * 会命中 {@code fail(T data, String msg)} 泛型重载, 使业务码被包成 999、真码落 data。</p>
     *
     * @param code 业务码原文
     * @return 数字业务码; 空或非数字返回 {@code null}
     */
    private static Integer parseBusinessCode(String code) {
        if (StrUtil.isBlank(code)) {
            return null;
        }
        try {
            return Integer.valueOf(code.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /**
     * 业务异常 — 可提前预知, warn 级别只打印抛出位置, 不输出堆栈
     *
     * @param e 业务异常
     * @return 失败响应
     */
    @ExceptionHandler(BusinessException.class)
    public PlatformResult<?> handleBusinessException(BusinessException e) {
        log.warn("【业务异常】code={}, message={}, at={}", e.getCode(), e.getMessage(), throwLocation(e));
        Integer code = e.getCode() == null ? BaseErrorCode.CUSTOM.getCode() : e.getCode();
        return PlatformResult.fail(code, e.getMessage());
    }

    /**
     * 缺少必要请求参数
     *
     * @param e 缺参异常
     * @return 失败响应
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public PlatformResult<?> handleMissingServletRequestParameterException(MissingServletRequestParameterException e) {
        return PlatformResult.fail(HttpStatus.BAD_REQUEST.value(), String.format("缺少必要参数[%s]", e.getParameterName()));
    }

    /**
     * 请求体参数校验失败(@RequestBody + @Valid)
     *
     * <p>逐字段取 javadoc 首行作业务名, 与 hibernate-validator 默认文案拼接。</p>
     *
     * @param e 校验异常
     * @return 失败响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public PlatformResult<?> handleMethodArgumentNotValid(MethodArgumentNotValidException e) {
        Object target = e.getBindingResult().getTarget();
        Class<?> targetClass = resolveUserClass(target);
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> prependFieldComment(targetClass, fieldError.getField(), fieldError.getDefaultMessage()))
                .collect(Collectors.joining(";\n"));
        log.warn("参数校验失败: {}", message);
        return PlatformResult.fail(BaseErrorCode.PARAM_JSON.getCode(), message);
    }

    /**
     * 单参校验失败(@Validated 标注类 + 方法级 @NotNull 等)
     *
     * @param e 约束违反异常
     * @return 失败响应
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public PlatformResult<?> handleConstraintViolation(ConstraintViolationException e) {
        Set<ConstraintViolation<?>> violations = e.getConstraintViolations();
        String message = violations.stream()
                .map(violation -> {
                    Object leafBean = violation.getLeafBean();
                    Class<?> targetClass = resolveUserClass(leafBean);
                    String fieldName = lastPropertyName(violation);
                    return prependFieldComment(targetClass, fieldName, violation.getMessage());
                })
                .collect(Collectors.joining(";\n"));
        log.warn("参数校验失败: {}", message);
        return PlatformResult.fail(BaseErrorCode.PARAM_JSON.getCode(), message);
    }

    /**
     * 表单/查询参数绑定校验失败
     *
     * @param e 绑定异常
     * @return 失败响应
     */
    @ExceptionHandler(BindException.class)
    public PlatformResult<?> handleBindException(BindException e) {
        Object target = e.getBindingResult().getTarget();
        Class<?> targetClass = resolveUserClass(target);
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> prependFieldComment(targetClass, fieldError.getField(), fieldError.getDefaultMessage()))
                .collect(Collectors.joining(";\n"));
        log.warn("参数绑定失败: {}", message);
        return PlatformResult.fail(BaseErrorCode.PARAM_JSON.getCode(), message);
    }

    /**
     * 请求方式不支持
     *
     * @param e 请求方式不支持异常
     * @return 失败响应
     */
    @ExceptionHandler({HttpRequestMethodNotSupportedException.class})
    public PlatformResult<?> handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException e) {
        return PlatformResult.fail("不支持'" + e.getMethod() + "'请求");
    }

    /**
     * 未登录 — sa-token 校验登录态失败
     *
     * @param e 未登录异常
     * @return 失败响应
     */
    @ExceptionHandler(NotLoginException.class)
    public PlatformResult<?> handleNotLogin(NotLoginException e) {
        log.warn("未登录: {}", e.getMessage());
        return PlatformResult.fail(BaseErrorCode.USER_NOT_LOGIN.getCode(), "登录状态失效, 请重新登录");
    }

    /**
     * 无功能权限 — sa-token 鉴权失败, 直出所缺功能显示名
     *
     * @param e 权限不足异常
     * @return 失败响应
     */
    @ExceptionHandler(NotPermissionException.class)
    public PlatformResult<?> handleNotPermission(NotPermissionException e) {
        log.warn("权限不足: {}", e.getPermission());
        return PlatformResult.fail(BaseErrorCode.NO_AUTH.getCode(), StrUtil.format("无操作权限: {}", e.getPermission()));
    }

    /**
     * 兜底异常
     *
     * @param e       异常
     * @param request 请求
     * @return 失败响应
     */
    @ExceptionHandler(Exception.class)
    public PlatformResult<?> handleException(Exception e, HttpServletRequest request) {
        log.error("系统异常", e);
        return PlatformResult.fail(BaseErrorCode.SERVER.getCode(), UNKNOWN_ERROR_MESSAGE);
    }

    /**
     * 取异常抛出位置: 栈顶帧即构造/抛出点
     *
     * <p>业务异常不打印堆栈, 仅凭该位置定位到源码行。</p>
     *
     * @param e 异常
     * @return 类#方法(文件:行); 无栈时返回 unknown
     */
    private static String throwLocation(Throwable e) {
        StackTraceElement[] frames = e.getStackTrace();
        if (frames == null || frames.length == 0) {
            return "unknown";
        }
        StackTraceElement top = frames[0];
        return top.getClassName() + "#" + top.getMethodName()
                + "(" + top.getFileName() + ":" + top.getLineNumber() + ")";
    }

    /**
     * 取字段 javadoc 首行业务名, 拼在默认校验文案前
     *
     * <p>解析失败(无源码/找不到字段)时降级为仅默认文案, 不影响主流程。</p>
     *
     * @param targetClass 被校验类, 为 null 时不拼业务名
     * @param fieldName   字段名
     * @param defaultMsg  校验默认文案(手写 message 或 i18n 默认)
     * @return 拼接后的错误文案
     */
    private String prependFieldComment(Class<?> targetClass, String fieldName, String defaultMsg) {
        if (targetClass == null) {
            log.warn("参数字段 Javadoc 解析跳过: targetClass=null, fieldName={}, reason=校验对象为空", fieldName);
            return defaultMsg;
        }
        try {
            JavaClass javaClass = CommonUtil.findJavaClass(targetClass);
            JavaField javaField = CommonUtil.findJavaField(javaClass, fieldName);
            if (javaField == null) {
                log.warn("参数字段 Javadoc 解析失败: targetClass={}, fieldName={}, reason=字段不存在",
                        targetClass.getName(), fieldName);
                return defaultMsg;
            }
            String comment = firstLine(javaField.getComment());
            return StrUtil.isBlank(comment) ? defaultMsg : StrUtil.format("[{}]{}", comment, defaultMsg);
        } catch (Exception ex) {
            log.warn("参数字段 Javadoc 解析失败: targetClass={}, fieldName={}, reason={}",
                    targetClass.getName(), fieldName, ex.getMessage(), ex);
            return defaultMsg;
        }
    }

    /**
     * 取校验对象的用户类, 去除 Spring 代理类影响
     *
     * @param target 校验对象
     * @return 用户类, 对象为空时返回 null
     */
    private Class<?> resolveUserClass(Object target) {
        return target == null ? null : ClassUtils.getUserClass(target);
    }

    /**
     * 取约束路径中的最后一个节点名
     *
     * @param violation 校验违反信息
     * @return 最后一个路径节点名
     */
    private String lastPropertyName(ConstraintViolation<?> violation) {
        String fieldName = "";
        for (Path.Node node : violation.getPropertyPath()) {
            if (StrUtil.isNotBlank(node.getName())) {
                fieldName = node.getName();
            }
        }
        return fieldName;
    }

    /**
     * 取 javadoc 注释首行业务语义(截到首个逗号/句号/分号/换行)
     *
     * @param comment 完整 javadoc 注释体
     * @return 首行业务名, 空注释返回空串
     */
    private String firstLine(String comment) {
        if (StrUtil.isBlank(comment)) {
            return "";
        }
        String head = comment;
        for (char stop : JAVADOC_HEAD_STOPS) {
            head = StrUtil.subBefore(head, stop, false);
        }
        return head.trim();
    }
}
