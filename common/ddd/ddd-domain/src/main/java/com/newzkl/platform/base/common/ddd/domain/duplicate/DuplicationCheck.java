package com.newzkl.platform.base.common.ddd.domain.duplicate;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 重复提交校验注解
 *
 * <p>标注即按本注解参数模型 ({@link #enabled()}/{@link #time()}/{@link #message()}/{@link #type()})
 * 覆盖全局默认模型: web 写端点由 {@code DuplicationCheckInterceptor} (ddd-action) 处理,
 * 非 controller 方法 (service / repository 等) 由 {@code DuplicationCheckAspect} 处理;
 * {@code enabled=false} 即放行, 用于给全局默认拦截开口子。未标注的 web 写端点按
 * {@link DuplicationCheckModel#DEFAULT} 全局拦截</p>
 *
 * @author 孔祥基
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DuplicationCheck {

    /**
     * 字段判断代码 (spel), 仅 type > 1 且走切面 (非 controller 方法) 时生效;
     * web 端点不支持 SpEL, 参数维度由 queryString / 报文散列覆盖
     *
     * @return spel
     */
    String value() default "";

    /**
     * 是否开启重复提交校验
     *
     * @return 是否开启
     */
    boolean enabled() default true;

    /**
     * 重复提交校验时间间隔 (毫秒)
     *
     * @return 间隔
     */
    long time() default 1000;

    /**
     * 重复提交校验提示信息
     *
     * @return 提示信息
     */
    String message() default "请勿重复提交";

    /**
     * 校验类型: 1-校验请求地址; 2-校验请求地址 + 请求参数
     *
     * @return 类型
     */
    int type() default 2;
}
