package com.newzkl.platform.base.biz.goods.model.tag;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import lombok.Getter;
import java.util.Set;

/**
 * SPU 标签统一定义
 */
@Getter
public enum SpuTagDefinition implements IEnum<String> {
    /** 平台推荐 */
    PLATFORM_RECOMMEND(false, false, false),
    /** 新品 */
    NEW_PRODUCT(true, false, false),
    /** 热卖 */
    HOT_SALE(true, false, false),
    /** 高毛利 */
    HIGH_MARGIN(true, true, false),
    /** 增长快 */
    FAST_GROWTH(false, false, false),
    /** 知链·e存证 */
    CHAIN_EVIDENCE(true, false, false),
    /** 短视频 */
    SHORT_VIDEO(true, false, true),
    /** 低售后率 */
    LOW_AFTER_SALES(true, false, false),
    /** 七天无理由 */
    SEVEN_DAY_RETURN(false, false, false),
    /** 发货时效 */
    DELIVERY_TIME(true, false, true),
    /** 包邮 */
    FREE_SHIPPING(true, false, true),
    /** 供货稳定 */
    STABLE_SUPPLY(true, false, false);

    /**
     * 稳定标签编码
     */
    @EnumValue
    @JsonValue
    private final String code;

    /**
     * 是否启用展示
     */
    private final boolean enabled;

    /**
     * 是否读时派生
     */
    private final boolean derived;

    /**
     * 可见身份名单
     */
    private final Set<Identity> visibleIdentities;

    SpuTagDefinition(boolean enabled, boolean sensitive, boolean derived) {
        this.code = name();
        this.enabled = enabled;
        this.derived = derived;
        this.visibleIdentities = sensitive
                ? Set.of(Identity.PLATFORM, Identity.EMP, Identity.CHANNEL, Identity.MMT_CHANNEL)
                : Set.of(Identity.values());
    }

    /**
     * 枚举描述
     *
     * @return 稳定编码
     */
    @Override
    public String getValue() {
        return code;
    }

    /**
     * 判断访问者是否有权查看
     *
     * @param identity 当前有效身份
     * @return 是否允许展示
     */
    public boolean visibleTo(Identity identity) {
        return identity != null && visibleIdentities.contains(identity);
    }

    /**
     * 解析稳定编码
     *
     * @param code 编码
     * @return 已定义标签，未知时为空
     */
    public static SpuTagDefinition fromCode(String code) {
        for (SpuTagDefinition definition : values()) {
            if (definition.code.equals(code)) {
                return definition;
            }
        }
        return null;
    }
}
