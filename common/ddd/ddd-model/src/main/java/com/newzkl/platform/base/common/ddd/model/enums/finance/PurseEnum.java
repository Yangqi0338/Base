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
        /**
         * CCI 账户 (分销奖励币, 与现金 1:1, 可抵扣商品支付, 不可提现)
         */
        CCI(14, false, "CCI账户"),
        /**
         * 余额账户 (C 端现金余额, 与现金 1:1, 可抵扣商品支付, 支持提现)
         */
        BALANCE(15, true, "余额账户"),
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
        /** 算力账户充值 */
        COMPUTING_RECHARGE(29, "算力账户充值"),
        /** 套餐购买 (基础额度) */
        PACKAGE_BUY(30, "套餐购买"),
        /** 套餐赠送额度 */
        PACKAGE_GIFT(31, "套餐赠送"),
        /** 上链扣费-赠送 (链账户扣次命中赠送槽位的部分) */
        BLOCKCHAIN_DEDUCT_GIFT(32, "上链扣费-赠送"),
        /** 上链返还-赠送 (上链失败返还命中赠送槽位的部分) */
        BLOCKCHAIN_REFUND_GIFT(33, "上链返还-赠送"),
        /** 区块链套餐购买 (替代已下线的区块链账户充值 28, 链账户购买扣款与充值入账统一走此类型) */
        BLOCKCHAIN_PACKAGE_BUY(34, "区块链套餐购买"),
        /** 服务套餐购买 */
        SERVICE_PACKAGE_BUY(35, "服务套餐购买"),
        /** CCI组合支付冻结 (拉起支付时 CCI 账户划入冻结列) */
        CCI_ORDER_PAY_FROZEN(36, "CCI组合支付冻结"),
        /** 余额组合支付解冻返还 (取消/支付超时关单解冻) */
        BALANCE_PAY_UNFREEZE(37, "余额组合支付解冻返还"),
        /** 分佣入账-余额 (CCI分销, 按佣金比例) */
        BALANCE_COMMISSION(38, "分佣入账-余额"),
        /** 分佣入账-CCI (CCI分销, 固定个数) */
        CCI_COMMISSION(39, "分佣入账-CCI"),
        /** CCI组合支付扣款 (拉起支付时直接出账) */
        CCI_ORDER_PAY_DEDUCT(40, "CCI组合支付扣款"),
        /** 余额组合支付扣款 (拉起支付时直接出账) */
        BALANCE_PAY_DEDUCT(41, "余额组合支付扣款"),
        /** CCI组合支付返还 (汇付支付失败: 取消/超时关单返还) */
        CCI_ORDER_PAY_REFUND(42, "CCI组合支付返还"),
        /** 余额组合支付返还 (汇付支付失败: 取消/超时关单返还) */
        BALANCE_PAY_REFUND(43, "余额组合支付返还"),
        /** 余额平台充值 (管理端给会员余额账户直接入账) */
        BALANCE_PLATFORM_RECHARGE(44, "余额平台充值"),
        /** CCI平台充值 (管理端给会员CCI账户直接入账) */
        CCI_PLATFORM_RECHARGE(45, "CCI平台充值"),
        /** CCI转赠转出 (会员间CCI转赠, 转出方出账) */
        CCI_TRANSFER_OUT(46, "CCI转赠转出"),
        /** CCI转赠转入 (会员间CCI转赠, 转入方入账) */
        CCI_TRANSFER_IN(47, "CCI转赠转入"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 双槽位科目的赠送槽配对流水类型
         *
         * <p>双槽位科目 (如 BLOCK_CHAIN) 一次动账可能同时命中基础槽与赠送槽, 落流水按槽位拆条:
         * 基础部分用原类型, 赠送部分用本方法返回的配对类型, 两条共用业务单号;
         * 无配对类型的动账返回 null, 单条落库</p>
         *
         * @return 赠送槽配对流水类型, 无配对返回 null
         */
        public AlterType giftPair() {
            return switch (this) {
                case BLOCKCHAIN_DEDUCT -> BLOCKCHAIN_DEDUCT_GIFT;
                case BLOCKCHAIN_REFUND -> BLOCKCHAIN_REFUND_GIFT;
                default -> null;
            };
        }

        /**
         * 组合支付扣款流水的返还配对类型
         *
         * <p>取消/支付超时关单后按扣款流水的配对类型落返还入账流水, 业务单号与扣款流水一致</p>
         *
         * @return 返还配对类型, 非组合支付扣款类型返回 null
         */
        public AlterType deductRefundPair() {
            return switch (this) {
                case CCI_ORDER_PAY_DEDUCT -> CCI_ORDER_PAY_REFUND;
                case BALANCE_PAY_DEDUCT -> BALANCE_PAY_REFUND;
                default -> null;
            };
        }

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
     * 记录类型
     *
     * <p>区分 account_tripartite_purse 表记录来源: 存量数据均为汇付开户, 会员端绑定银行卡为新类型</p>
     */
    @Getter
    @AllArgsConstructor
    public enum TripartitePurseDataType {
        /** 汇付开户 */
        HUI_FU(1, "汇付"),
        /** 绑定银行卡 */
        BANK_CARD(2, "绑定银行卡"),

        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 三方账号状态
     */
    @Getter
    @AllArgsConstructor
    public enum TermType implements IEnum<Integer> {
        /** 赠送 */
        GIFT(0, "赠送"),
        /** 基础 */
        BASE(1, "基础"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }
}
