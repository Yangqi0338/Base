package com.newzkl.platform.base.common.core.mybatis.handler;

import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.baomidou.mybatisplus.core.handlers.IJsonTypeHandler;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;

/**
 * List<枚举(IEnum)> ↔ 逗号拼接字符串列 的抽象 TypeHandler
 *
 * <p>写: 元素 {@link IEnum#getCodeStr()} 逗号拼接(IEnum 约定 code 为持久化值);
 * 读: 先按 codeStr 匹配, 再按 {@link Enum#name()} 兜底 —— 兼容 SQL CONCAT append 与历史
 * 混存(name/code 两种写法)的列数据; 不识别的段丢弃(父类已过滤 null)</p>
 *
 * <p>用法: 字段级 {@code @TableField(typeHandler = IEnumCommaListTypeHandler.class)}
 * + DO 类头 {@code @TableName(autoResultMap = true)}。MyBatis-Plus 会把字段反射信息
 * 传给 {@link #IEnumCommaListTypeHandler(Class, Field)}，由字段泛型取得枚举类型，故无需
 * 为每个枚举额外声明 handler 子类。</p>
 *
 * @author KC
 */
public class IEnumCommaListTypeHandler extends AbstractCommaListTypeHandler<IEnum<?>>
        implements IJsonTypeHandler<IEnum<?>> {

    /**
     * 枚举类型(解析目标)
     */
    private final Class<? extends Enum<?>> enumType;

    /**
     * 参数 SQL 绑定使用的无参构造器。写入只依赖 IEnum#getCodeStr(); 结果映射会使用字段构造器。
     */
    public IEnumCommaListTypeHandler() {
        this.enumType = null;
    }

    /**
     * MyBatis-Plus 字段感知构造器，从 List<E> 的字段泛型解析 E。
     *
     * @param propertyType 字段擦除类型，由 MyBatis-Plus 传入
     * @param field        实体字段
     */
    public IEnumCommaListTypeHandler(Class<?> propertyType, Field field) {
        this.enumType = resolveEnumType(field);
    }

    private static Class<? extends Enum<?>> resolveEnumType(Field field) {
        Type genericType = field.getGenericType();
        if (!(genericType instanceof ParameterizedType parameterizedType)) {
            throw new IllegalArgumentException("枚举逗号列表字段必须声明为 List<E>: " + field);
        }
        Type elementType = parameterizedType.getActualTypeArguments()[0];
        if (!(elementType instanceof Class<?> elementClass)
                || !elementClass.isEnum()
                || !IEnum.class.isAssignableFrom(elementClass)) {
            throw new IllegalArgumentException("枚举逗号列表元素必须是 Enum 且实现 IEnum: " + field);
        }
        @SuppressWarnings("unchecked")
        Class<? extends Enum<?>> enumClass = (Class<? extends Enum<?>>) (Class<?>) elementClass.asSubclass(Enum.class);
        return enumClass;
    }

    @Override
    protected String format(IEnum<?> element) {
        return element.getCodeStr();
    }

    /**
     * IJsonTypeHandler 仅用于触发 MyBatis-Plus 的字段感知构造器；实际列格式仍为逗号字符串。
     */
    @Override
    public String toJson(IEnum<?> element) {
        return format(element);
    }

    /**
     * 字符串段还原为字段声明的具体枚举。
     */
    @Override
    public IEnum<?> parse(String segment) {
        if (enumType == null) {
            throw new IllegalStateException("枚举逗号列表 handler 缺少字段泛型信息");
        }
        for (Enum<?> constant : enumType.getEnumConstants()) {
            IEnum<?> candidate = (IEnum<?>) constant;
            if (candidate.getCodeStr().equals(segment) || constant.name().equals(segment)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * MyBatis 参数绑定构造器；属性类型通常是 {@code List.class}，不包含元素枚举信息。
     *
     * @param propertyType 属性擦除类型，字段映射时通常为 {@code List.class}
     */
    public IEnumCommaListTypeHandler(Class<?> propertyType) {
        this.enumType = propertyType != null && propertyType.isEnum()
                && IEnum.class.isAssignableFrom(propertyType)
                ? propertyType.asSubclass(Enum.class)
                : null;
    }
}
