package com.newzkl.platform.base.common.core.utils.generator;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;

/**
 * 编码 / ID 生成器接口
 *
 * @author fang
 */
public interface Generator {
    /**
     * 生成下一个数值 ID
     *
     * @param entity 上下文参数
     * @return 生成的数值
     */
    Number nextId(Object entity);

    /**
     * 生成下一个字符串编码
     *
     * @param entity 上下文参数
     * @return 生成的编码
     */
    String nextUUID(Object... entity);

    default Integer getLength(Object... entity) {
        return NumberUtil.parseInt(StrUtil.toStringOrNull(ArrayUtil.get(entity, 0)));
    }

}
