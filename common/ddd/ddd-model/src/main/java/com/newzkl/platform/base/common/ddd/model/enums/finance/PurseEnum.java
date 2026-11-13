package com.newzkl.platform.base.common.ddd.model.enums.finance;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;
import java.util.Arrays;

/**
 * @author niu
 * @description: 钱包枚举
 * @date 2023/12/18 10:04
 */
public class PurseEnum implements Serializable {

    /**
     * 财务用户类型
     */
    @Getter
    @AllArgsConstructor
    public enum User implements IEnum<Integer> {
        /** 会员 */
        MEMBER(0, AccountEnum.Identity.MEMBER),
        /** 供应商 */
        SUPPLIER(1, AccountEnum.Identity.SUPPLIER),
        /** 渠道商 */
        CHANNEL(2, AccountEnum.Identity.CHANNEL),
        MMT_CHANNEL(3, AccountEnum.Identity.MMT_CHANNEL),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final AccountEnum.Identity identity;

        public static User getByRole(AccountEnum.Identity identity) {
            return Arrays.stream(values())
                    .filter(it -> it.getIdentity() == identity)
                    .findFirst()
                    .orElse(null);
        }

        /**
         * 通过 code 获取枚举实例
         *
         * @param code 客户类型码
         * @return 枚举实例 (未知码返回 null)
         */
        public static User getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }

        @Override
        public String getValue() {
            return identity.getValue();
        }
    }

    /**
     * 钱包类型
     */
    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {
        /** 总账户 */
        TOTAL(0, false, "总账户"),
        /** 商品分润账户 */
        GOODS_INCOME(11, true, "商品分润账户"),
        /** 商品货款结余账户 */
        SUPPLIER_INCOME(13, true, true, "商品货款结余账户"),
        /** 采购金账户 */
        PURCHASE(2, true, "采购金账户"),
        /** 保证金账户 */
        PROMISE(3, true, "保证金账户"),
        /** 营销账户 */
        MARKETING(4, false, "营销账户"),
        /** 商品位 */
        GOODS_SEAT(5, false, "商品位", false, true),
        /** 区块链账户 */
        BLOCK_CHAIN(6, false, "区块链账户", false, true),
        /**
         * 算力账户
         */
        COMPUTING(7, false, "算力账户", false, true),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        /**
         * 是否计入总账户
         */
        private final boolean totalRelation;
        /**
         * 是否是分单位
         */
        private final boolean centUnit;
        /** 能否为负数 */
        private final boolean isNegative;
        /** 是否有期限金额 */
        private final boolean hasTerm;
        /** 文本 */
        private final String value;

        public static Type findByType(Integer type) {
            return Arrays.stream(values())
                    .filter(extension -> extension.getCode().equals(type))
                    .findFirst()
                    .orElse(null);
        }

        Type(Integer code, boolean totalRelation, String value, boolean centUnit) {
            this(code, totalRelation, value, false, centUnit, false);
        }

        Type(Integer code, boolean totalRelation, boolean isNegative, String value) {
            this(code, totalRelation, value, isNegative, true, false);
        }

        Type(Integer code, boolean totalRelation, String value) {
            this(code, totalRelation, false, value);
        }
        Type(Integer code, boolean totalRelation, String value, boolean centUnit, boolean hasTerm) {
            this(code, totalRelation, value, false, centUnit, hasTerm);
        }


        Type(Integer code, boolean totalRelation, String value, boolean isNegative, boolean centUnit, boolean hasTerm) {
            this.code = code;
            this.value = value;
            this.totalRelation = totalRelation;
            this.isNegative = isNegative;
            this.hasTerm = hasTerm;
            this.centUnit = centUnit;
        }
    }

    /**
     * 账户变动记录类型
     */
    @Getter
    @AllArgsConstructor
    public enum AlterType implements IEnum<Integer> {
        /** 转出 */
        ROLL_OUT(1, "转出"),
        /** 订单支付 */
        ORDER_PAY(2, "订单支付"),
        /** 采购金充值 */
        RECHARGE(3, "采购金充值"),
        /** 售后退款 */
        SELL_AFTER(4, "售后退款"),
        /** 渠道商订单结算 */
        SUPPLIER_SETTLE(5, "渠道商订单结算"),
        /** 分润 */
        EARNING(6, "分润"),
        /**
         * 供应商订单结算补充保证金
         */
        SUPPLIER_SETTLE_SUB_DEPOSIT(10, "供应商订单结算补充保证金"),
        /** 供应商运营账户充值 */
        SUPPLIER_OPERATOR_RECHARGE(11, "供应商运营账户充值"),
        /** 商品位购买 */
        GOODS_POSITION_BUY(12, "商品位购买"),
        /** 平台赠送商品位 */
        PLATFORM_GIFT_GOODS_SEAT(13, "平台赠送商品位"),
        /** 商品审核失败或终止审核返还商品位 */
        SUPPLIER_GOODS_POSITION_ADD(14, "商品审核失败或终止审核返还商品位"),
        /** 商品提交平台扣除商品位 */
        SUPPLIER_GOODS_POSITION_SUB(15, "商品提交平台扣除商品位"),
        /**
         * 渠道商下游同步
         */
        CHANNEL_SYNC_DOWNSTREAM(16, "渠道商下游同步"),
        /** 订单流水分红 */
        BILL_ORDER_AWARD_INCOME(17, "订单流水分红"),
        /** 保证金充值 */
        SUPPLIER_PROMISE(18, "保证金充值"),
        /**
         * 商品上架扣除商品位
         */
        GOODS_POSITION_SUB(19, "商品上架扣除商品位"),
        /**
         * 商品下架返还商品位
         */
        GOODS_POSITION_ADD(20, "商品下架返还商品位"),
        /** 转出审核拒绝 */
        ROLL_OUT_REFUSE(21, "转出审核拒绝"),
        CHANNEL_SETTLE(22, "渠道商订单结算"),
        /** AI 任务扣减 */
        AI_TASK_DEDUCT(23, "AI任务扣减"),
        /** AI 任务失败返还 */
        AI_TASK_REFUND(24, "AI任务失败返还"),
        /** 供应商反向结算扣款 (已结算后退款冲正, 收益账户允许负形成欠款) */
        SUPPLIER_SETTLE_DEDUCT(25, "供应商反向结算扣款"),
        /** 上链扣费 */
        BLOCKCHAIN_DEDUCT(26, "上链扣费"),
        /** 上链失败返还 */
        BLOCKCHAIN_REFUND(27, "上链失败返还"),
        /** 区块链账户充值 */
        BLOCKCHAIN_RECHARGE(28, "区块链账户充值"),
        /** 算力账户充值 */
        COMPUTING_RECHARGE(29, "算力账户充值"),
        /** 套餐购买 (基础额度) */
        PACKAGE_BUY(30, "套餐购买"),
        /** 套餐赠送额度 */
        PACKAGE_GIFT(31, "套餐赠送"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 通过code获取枚举实例
         */
        public static AlterType getByType(Integer type) {
            return Arrays.stream(values())
                    .filter(item -> item.getCode().equals(type))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 三方账号平台
     */
    @Getter
    @AllArgsConstructor
    public enum TripartitePurchasePlatform {
        /** 汇付 */
        HUI_FU("0", "汇付"),

        ;

        @EnumValue
        @JsonValue
        private final String value;
        private final String info;
    }

    /**
     * 三方账号状态
     */
    @Getter
    @AllArgsConstructor
    public enum TripartitePurchaseStatus {
        /** 绑卡审核中 */
        BIND_SYNC("BIND_SYNC", "绑卡审核中"),
        /** 绑卡失败 */
        BIND_FAIL("BIND_FAIL", "绑卡失败"),
        /** 正常 */
        NORMAL("NORMAL", "正常"),

        ;

        @EnumValue
        @JsonValue
        private final String value;
        private final String desc;
    }

    /**
     * 三方账号状态
     */
    @Getter
    @AllArgsConstructor
    public enum TermType implements IEnum<Integer> {
        /** 赠送 */
        GIFT(0, "赠送"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }
}
