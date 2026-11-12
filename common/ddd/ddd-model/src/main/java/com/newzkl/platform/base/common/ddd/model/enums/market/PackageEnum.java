package com.newzkl.platform.base.common.ddd.model.enums.market;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用套餐枚举
 *
 * <p>套餐类型只映射额度单位与目标钱包科目; 可售身份、结算方式、限购均落套餐配置,
 * 不在类型上做分支</p>
 */
public class PackageEnum {

    /**
     * 套餐类型
     */
    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {

        /**
         * 席位套餐
         */
        SEAT(1, "席位", "个", PurseEnum.Type.GOODS_SEAT),

        /**
         * 算力套餐
         */
        COMPUTING(2, "算力", "算力", PurseEnum.Type.COMPUTING),

        /**
         * 区块链上链次数套餐
         */
        BLOCKCHAIN(3, "上链次数", "次", PurseEnum.Type.BLOCK_CHAIN),
        ;

        /**
         * 类型编码
         */
        @EnumValue
        @JsonValue
        private final Integer code;

        /**
         * 类型名称
         */
        private final String value;

        /**
         * 额度单位文案
         */
        private final String quotaUnit;

        /**
         * 目标钱包科目
         */
        private final PurseEnum.Type purseType;
    }

    /**
     * 结算模式
     */
    @Getter
    @AllArgsConstructor
    public enum SettlementMode implements IEnum<Integer> {

        /**
         * 额度直入槽位: 1 分槽位 = 1 个单位
         */
        UNIT_SLOT(1, "额度直入槽位"),

        /**
         * 额度按单价折算: 分槽位 = 额度 × 额度单价
         */
        UNIT_PRICE(2, "额度按单价折算"),
        ;

        /**
         * 模式编码
         */
        @EnumValue
        @JsonValue
        private final Integer code;

        /**
         * 模式名称
         */
        private final String value;
    }

    /**
     * 限购维度
     */
    @Getter
    @AllArgsConstructor
    public enum LimitDimension implements IEnum<Integer> {

        /**
         * 同账号同套餐累计
         */
        ACCOUNT_PACKAGE(1, "账号+套餐"),

        /**
         * 同账号同类型累计
         */
        ACCOUNT_TYPE(2, "账号+类型"),
        ;

        /**
         * 维度编码
         */
        @EnumValue
        @JsonValue
        private final Integer code;

        /**
         * 维度名称
         */
        private final String value;
    }
}
