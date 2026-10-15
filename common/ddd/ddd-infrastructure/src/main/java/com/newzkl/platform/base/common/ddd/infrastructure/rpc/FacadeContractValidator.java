package com.newzkl.platform.base.common.ddd.infrastructure.rpc;

import com.newzkl.platform.base.common.core.utils.common.CommonUtil;

import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * facade 门面契约校验器
 *
 * <p>三项约束统一入口: ① facade 字段必须 {@link RpcReference} 注入; ② facade 方法入参只准非基础类对象或
 * {@code Collection<非基础类对象>}, 且对象必须实现 {@link Serializable}; ③ 每次调用前用
 * {@link CommonUtil#validate(Object, Class[])} 校验入参。①② 启动期由 {@link RpcReferenceBeanPostProcessor}
 * 触发, 违规直接阻断启动; ③ 由惰性代理在调用期触发, 违规抛参数异常</p>
 *
 * <p>基础类判据: 原始类型、数组、枚举、接口、{@code java.*} / {@code javax.*} 下的非集合类型
 * (包装类 / String / BigDecimal / 日期 / Map 等)</p>
 *
 * @author KC
 */
public final class FacadeContractValidator {

    /**
     * facade 接口包名前缀, 仅本公司包内的 facade 受约束
     */
    private static final String FACADE_PACKAGE_PREFIX = "com.newzkl";

    /**
     * facade 接口包名片段
     */
    private static final String FACADE_PACKAGE_SEGMENT = ".facade";

    /**
     * facade 接口名后缀
     */
    private static final String FACADE_NAME_SUFFIX = "Facade";

    /**
     * 已通过签名校验的 facade 接口, 同一接口多处注入只校验一次
     */
    private static final Map<Class<?>, Boolean> CHECKED = new ConcurrentHashMap<>();

    private FacadeContractValidator() {
    }

    /**
     * 判断类型是否为 facade 门面接口
     *
     * @param type 字段类型
     * @return 本公司包内 {@code .facade} 包下以 Facade 结尾的接口返回 true
     */
    public static boolean isFacade(Class<?> type) {
        return type.isInterface()
                && type.getSimpleName().endsWith(FACADE_NAME_SUFFIX)
                && type.getPackageName().startsWith(FACADE_PACKAGE_PREFIX)
                && type.getPackageName().contains(FACADE_PACKAGE_SEGMENT);
    }

    /**
     * 校验 facade 字段注入方式
     *
     * @param beanName bean 名称
     * @param field    字段
     * @throws IllegalStateException facade 字段未标 {@link RpcReference}
     */
    public static void checkInjection(String beanName, Field field) {
        if (field.isAnnotationPresent(RpcReference.class) || !isFacade(field.getType())) {
            return;
        }
        throw new IllegalStateException(String.format(
                "facade 引用必须使用 @RpcReference 注入: bean=%s, field=%s.%s(%s)",
                beanName, field.getDeclaringClass().getName(), field.getName(), field.getType().getName()));
    }

    /**
     * 校验 facade 接口全部方法入参签名
     *
     * <p>无参方法放行; 每个入参须为非基础类对象或 {@code Collection<非基础类对象>}, 对象须实现
     * {@link Serializable}。违规项一次性汇总抛出, 便于一轮改完</p>
     *
     * @param facadeType facade 接口
     * @throws IllegalStateException 存在违规入参
     */
    public static void checkSignature(Class<?> facadeType) {
        if (CHECKED.containsKey(facadeType)) {
            return;
        }
        List<String> violations = new ArrayList<>();
        for (Method method : facadeType.getMethods()) {
            if (Modifier.isStatic(method.getModifiers()) || method.getDeclaringClass() == Object.class) {
                continue;
            }
            Type[] paramTypes = method.getGenericParameterTypes();
            for (int i = 0; i < paramTypes.length; i++) {
                if (!isAllowedParam(paramTypes[i])) {
                    violations.add(method.getName() + "#arg" + i + "(" + paramTypes[i].getTypeName() + ")");
                }
            }
        }
        if (!violations.isEmpty()) {
            throw new IllegalStateException(String.format(
                    "facade 入参必须为实现 Serializable 的非基础类对象或其集合: %s -> %s",
                    facadeType.getName(), String.join(", ", violations)));
        }
        CHECKED.put(facadeType, Boolean.TRUE);
    }

    /**
     * 调用前校验 facade 入参
     *
     * <p>null 入参跳过(由 provider 自行处理); 集合入参逐元素校验; 其余入参整体校验, 嵌套对象需字段标
     * {@code @Valid} 才级联</p>
     *
     * @param args 调用入参, 无参时为 null
     */
    public static void validateArgs(Object[] args) {
        if (args == null) {
            return;
        }
        for (Object arg : args) {
            if (arg instanceof Collection<?> collection) {
                for (Object element : collection) {
                    validateOne(element);
                }
            } else {
                validateOne(arg);
            }
        }
    }

    /**
     * 校验单个入参对象
     *
     * @param arg 入参对象
     */
    private static void validateOne(Object arg) {
        if (arg != null) {
            CommonUtil.validate(arg);
        }
    }

    /**
     * 判断入参类型是否合规
     *
     * @param type 入参泛型类型
     * @return 非基础类对象或其集合返回 true
     */
    private static boolean isAllowedParam(Type type) {
        if (type instanceof Class<?> clazz) {
            return isValueObject(clazz);
        }
        if (type instanceof ParameterizedType parameterized
                && parameterized.getRawType() instanceof Class<?> raw
                && Collection.class.isAssignableFrom(raw)) {
            Type element = parameterized.getActualTypeArguments()[0];
            return element instanceof Class<?> elementClass && isValueObject(elementClass);
        }
        return false;
    }

    /**
     * 判断类是否为可序列化的非基础类对象
     *
     * @param clazz 类
     * @return 非原始/数组/枚举/接口/JDK 类型且实现 Serializable 返回 true
     */
    private static boolean isValueObject(Class<?> clazz) {
        if (clazz.isPrimitive() || clazz.isArray() || clazz.isEnum() || clazz.isInterface()) {
            return false;
        }
        String name = clazz.getName();
        if (name.startsWith("java.") || name.startsWith("javax.")) {
            return false;
        }
        return Serializable.class.isAssignableFrom(clazz);
    }
}
