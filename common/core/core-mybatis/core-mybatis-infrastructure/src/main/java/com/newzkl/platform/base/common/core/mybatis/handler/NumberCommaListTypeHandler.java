package com.newzkl.platform.base.common.core.mybatis.handler;

import java.math.BigDecimal;
import java.util.List;

/**
 * List<Number> ↔ 逗号拼接字符串列
 *
 * <p>读出归一: 整数值段转 Long, 含小数点/科学计数段转 BigDecimal;
 * 不再区分写入前的 Integer/Long 原始声明, 字段统一声明 List 数字类型即可</p>
 *
 * @author KC
 */
public class NumberCommaListTypeHandler extends AbstractCommaListTypeHandler<Number> {

    @Override
    protected Number parse(String segment) {
        if (segment.indexOf('.') >= 0 || segment.indexOf('e') >= 0 || segment.indexOf('E') >= 0) {
            return new BigDecimal(segment);
        }
        try {
            return Long.valueOf(segment);
        } catch (NumberFormatException e) {
            // 溢出 Long 的整数段兜底 BigDecimal
            return new BigDecimal(segment);
        }
    }
}
