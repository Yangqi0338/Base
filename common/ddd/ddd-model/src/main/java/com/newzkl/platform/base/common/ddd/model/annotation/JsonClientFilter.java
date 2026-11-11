package com.newzkl.platform.base.common.ddd.model.annotation;

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * JSON 身份过滤注解
 *
 * <p>标在字段/getter 上, 序列化时按当前请求人 client 决定该字段是否输出:
 * value=true(默认) 为黑名单, 名单内 client 隐藏该字段; value=false 为白名单, 仅名单内 client 可见</p>
 * <p>取不到当前 client(未登录公开端点、MQ/Job 线程)视为不在名单: 黑名单字段照常输出, 白名单字段隐藏</p>
 * <p>只作用于序列化出参, 不影响入参反序列化; 实际写出器由 ddd-action 的 JsonClientFilterSerializerModifier 注入</p>
 *
 * @author KC
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD})
@JacksonAnnotationsInside
public @interface JsonClientFilter {

    /**
     * 过滤方向
     *
     * <p>true=黑名单: 名单内 client 隐藏该字段; false=白名单: 仅名单内 client 可见</p>
     *
     * @return 是否对名单内 client 隐藏
     */
    boolean value() default true;

    /**
     * 身份名单
     *
     * <p>任一元素命中当前请求 client 即视为在名单内; 空名单时黑名单对所有人显示、白名单对所有人隐藏</p>
     *
     * @return 客户端身份数组
     */
    AccountEnum.Client[] client();
}