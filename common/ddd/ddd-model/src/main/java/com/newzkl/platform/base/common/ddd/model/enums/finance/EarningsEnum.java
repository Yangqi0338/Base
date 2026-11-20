package com.newzkl.platform.base.common.ddd.model.enums.finance;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;
import java.util.Arrays;
import java.util.stream.Stream;

/**
 * @author niu
 * @description: 分润枚举
 * @date 2023/12/18 16:59
 */
public class EarningsEnum implements Serializable {

    /**
     * 消费类型
     */
    @AllArgsConstructor
    @Getter
    public enum ConsumeType implements IEnum<Integer> {
        /**
         * 礼包
         */
        PICK_PACK(1, "礼包"),
        /** 渠道商充值 */
        RECHARGE(2, "渠道商充值"),
        /** 商品 */
        GOODS(3, "商品"),
        /** 供应商运营账户充值 */
        SUPPLIER_RECHARGE(5, "供应商运营账户充值"),
        /** 分红 */
        DIVIDEND_BONUS(6, "分红"),
        /** 商品席位 */
        GOODS_SEAT(7, "商品席位"),
        /** 数智门店 */
        STORE(8, "数智门店"),
        /** 课程 */
        COURSE(9, "课程"),

        /** 区块链套餐购买 (沿用已下线的区块链账户充值码位 10, 存量待支付回调走套餐分支) */
        BLOCK_CHAIN_PACKAGE(10, "区块链套餐购买"),
        /** 算力账户充值 */
        COMPUTING_RECHARGE(11, "算力账户充值"),
        /** 算力套餐 */
        COMPUTING_PACKAGE(12, "算力套餐"),
        /** 服务套餐 */
        SERVICE_PACKAGE(13, "服务套餐"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 是否充值类消费
         *
         * <p>充值类消费受 {@code FinanceProperties} 单笔充值上下限约束</p>
         *
         * @return 渠道商充值、供应商运营账户充值、算力账户充值返回 true
         */
        public boolean isRecharge() {
            return this == RECHARGE || this == SUPPLIER_RECHARGE || this == COMPUTING_RECHARGE;
        }

        public static ConsumeType getByType(Integer consumeType) {
            return Stream.of(ConsumeType.values())
                    .filter(extension -> extension.getCode().equals(consumeType))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 贡献类型
     */
    @AllArgsConstructor
    @Getter
    public enum State implements IEnum<Integer> {
        /** 待结算 */
        SETTLE(0, "待结算"),
        /** 已结算 */
        FINISH(1, "已结算"),
        /** 已售后 */
        AFTER_SALE(2, "已售后"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 账户变动类型
     */
    @AllArgsConstructor
    @Getter
    public enum PurseAlterTypeEnum implements IEnum<Integer> {
        /** 进账 */
        IN(1, "进账", CommonEnum.Symbol.POSITIVE),
        /** 出账 */
        OUT(2, "出账", CommonEnum.Symbol.NEGATIVE),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
        private final CommonEnum.Symbol symbol;
    }

    /**
     * 消费类型对应分润得益角色code
     */
    @AllArgsConstructor
    @Getter
    public enum EarningType {
        /** 商品渠道商分润 */
        GOODS_CHANNEL(ConsumeType.GOODS, EarningsEnum.Type.CHANNEL, PurseEnum.User.CHANNEL, "商品渠道商分润"),
        ;

        private final ConsumeType consumeType;
        private final Type type;
        private final PurseEnum.User user;
        private final String value;

        public static EarningType getByRole(ConsumeType consumeType, Type type) {
            return Arrays.stream(values())
                    .filter(it -> it.consumeType == consumeType && it.type == type)
                    .findFirst()
                    .orElse(null);
        }

        public static EarningType getByRole(ConsumeType consumeType, AccountEnum.Identity identity) {
            return Arrays.stream(values())
                    .filter(it -> it.getConsumeType() == consumeType && (it.getUser() == null || it.getUser().getIdentity() == identity))
                    .findFirst()
                    .orElse(null);
        }

        public static EarningType getByUser(ConsumeType consumeType, PurseEnum.User user) {
            return Arrays.stream(values())
                    .filter(it -> it.getConsumeType() == consumeType && it.getUser() == user)
                    .findFirst()
                    .orElse(null);
        }
    }

    @AllArgsConstructor
    @Getter
    public enum Type {
        /** 渠道商分润 */
        CHANNEL(5, "渠道商分润"),
        ;
        @EnumValue
        @JsonValue
        private final Integer type;
        private final String info;
    }

    /**
     * 结算周期类型
     *
     * <p>与 {@link SettleEnum.Type} 同口径: {@code code} 同时用于 JSON 序列化 ({@code @JsonValue})
     * 与 MyBatis-Plus 枚举落库 ({@code @EnumValue})，避免出参变成枚举名/ordinal。</p>
     */
    @Getter
    @AllArgsConstructor
    public enum DataType {
        /** 每月固定 */
        MONTH_ONLY(0, "每月固定"),
        /** 商品审核完成 */
        GOODS_AUDIT(1, "商品审核完成"),
        ;
        @JsonValue
        @EnumValue
        private final Integer code;
        private final String value;
    }
}
