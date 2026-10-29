package com.newzkl.platform.base.common.ddd.model.enums.interaction;

import java.util.Arrays;

/**
 * 内容域推荐人群枚举
 *
 * <p>内容域独立声明 {@code CHANNEL} / {@code C_CLIENT} 两个枚举项, 避免依赖门店域。</p>
 *
 * @author KC
 */
public enum RecommendGroupEnum {

    /**
     * 渠道商
     *
     * <p>对应旧 {@code FinanceEnum.FinanceUser.CHANNEL}, 角色ID 1002</p>
     */
    CHANNEL,

    /**
     * C端用户
     *
     * <p>对应旧 {@code FinanceEnum.FinanceUser.C_CLIENT}, 角色ID 1000</p>
     */
    C_CLIENT;

    /**
     * 判断给定名称是否为合法推荐人群
     *
     * @param name 推荐人群名称, 允许为 null
     * @return true 表示合法
     */
    public static boolean contains(String name) {
        return Arrays.stream(values()).anyMatch(it -> it.name().equals(name));
    }
}
