package com.newzkl.platform.base.common.core.model.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 断言助手语义测试
 *
 * @author KC
 */
class ThrowsExceptionTest {

    /**
     * isTrue 按错误码模板格式化文案
     */
    @Test
    void isTrueFormatsByErrorCode() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ThrowsException.isTrue(true, BaseErrorCode.PARAM, "订单ID"));
        assertEquals(BaseErrorCode.PARAM.getCode(), ex.getCode());
        assertEquals("参数异常:订单ID", ex.getMessage());
    }

    /**
     * isTrue + int 错误码: 原样输出文案
     */
    @Test
    void isTrueWithIntCodeKeepsMessage() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ThrowsException.isTrue(true, BaseErrorCode.PARAM.getCode(), "参数不合法"));
        assertEquals("参数不合法", ex.getMessage());
    }

    /**
     * isNull 文案由调用方给全, 不再自动拼接
     */
    @Test
    void isNullKeepsGivenMessage() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ThrowsException.isNull(null, BaseErrorCode.NODATA, "订单记录不存在"));
        assertEquals("订单记录不存在", ex.getMessage());
    }

    /**
     * isNull + PARAM 也原样输出文案
     */
    @Test
    void isNullWithParamKeepsGivenMessage() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ThrowsException.isNull(null, BaseErrorCode.PARAM, "订单ID不能为空"));
        assertEquals("订单ID不能为空", ex.getMessage());
    }

    /**
     * isFalse 条件成立时不抛
     */
    @Test
    void isFalsePassesWhenConditionTrue() {
        ThrowsException.isFalse(true, BaseErrorCode.PARAM, "不应抛出");
    }

    /**
     * 泛型返回: 调用可置于 return 位置且照常抛出
     */
    @Test
    void genericReturnFitsReturnPosition() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> pickName(null));
        assertEquals("名称缺失", ex.getMessage());
    }

    /**
     * 名称缺失即抛, 借 return 位置中断
     *
     * @param name 名称
     * @return 名称
     */
    private String pickName(String name) {
        return name != null ? name : ThrowsException.exception(BaseErrorCode.PARAM.getCode(), "名称缺失");
    }
}
