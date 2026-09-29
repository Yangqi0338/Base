package com.newzkl.platform.base.common.core.mybatis.handler;

import com.newzkl.platform.base.common.core.model.enums.IEnum;

import java.util.List;

/**
 * List<枚举(IEnum)> ↔ 逗号拼接字符串列 的抽象 TypeHandler
 *
 * <p>写: 元素 {@link IEnum#getCodeStr()} 逗号拼接(IEnum 约定 code 为持久化值);
 * 读: 先按 codeStr 匹配, 再按 {@link Enum#name()} 兜底 —— 兼容 SQL CONCAT append 与历史
 * 混存(name/code 两种写法)的列数据; 不识别的段丢弃(父类已过滤 null)</p>
 *
 * <p>用法: 每枚举一个具体子类, 如
 * {@code class OrderStateCommaListTypeHandler extends IEnumCommaListTypeHandler<OrderEnum.State>
 * { OrderStateCommaListTypeHandler() { super(OrderEnum.State.class); } }},
 * 字段级 {@code @TableField(typeHandler = ...)} + DO 类头 {@code @TableName(autoResultMap = true)}</p>
 *
 * @author KC
 */
public abstract class IEnumCommaListTypeHandler<E extends Enum<E> & IEnum<?>> extends AbstractCommaListTypeHandler<E> {

    /**
     * 枚举类型(解析目标)
     */
    private final Class<E> enumType;

    protected IEnumCommaListTypeHandler(Class<E> enumType) {
        this.enumType = enumType;
    }

    /**
     * 元素序列化: IEnum 持久化口径 codeStr
     */
    @Override
    protected String format(E element) {
        return element.getCodeStr();
    }

    /**
     * 字符串段还原: codeStr 优先, name 兜底; 不识别返回 null(父类过滤)
     */
    @Override
    protected E parse(String segment) {
        for (E candidate : enumType.getEnumConstants()) {
            if (candidate.getCodeStr().equals(segment) || candidate.name().equals(segment)) {
                return candidate;
            }
        }
        return null;
    }
}
