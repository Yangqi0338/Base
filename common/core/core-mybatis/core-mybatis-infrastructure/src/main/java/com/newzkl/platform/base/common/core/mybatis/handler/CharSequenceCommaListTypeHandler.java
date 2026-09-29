package com.newzkl.platform.base.common.core.mybatis.handler;

import java.util.List;

/**
 * List<CharSequence> ↔ 逗号拼接字符串列
 *
 * <p>元素即字符串, 原样拼接/拆分; 元素内不允许自带逗号</p>
 *
 * @author KC
 */
public class CharSequenceCommaListTypeHandler extends AbstractCommaListTypeHandler<CharSequence> {

    @Override
    protected CharSequence parse(String segment) {
        return segment;
    }
}
