package com.newzkl.platform.base.common.ddd.model.enums.blockchain;

import cn.hutool.json.JSONString;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;


import java.util.List;
import java.util.stream.Stream;

/**
 * 区块链/存证域枚举集合
 */
public class BlockchainEnum {

    /**
     * 存证业务类型
     *
     */
    @Getter
    public enum BizType implements JSONString {

        /**
         * 商品审核通过
         */
        GOODS_AUDIT(1, "商品审核通过", "goods:spu:audit:pass", PurseEnum.User.SUPPLIER),

        /**
         * 订单支付成功
         */
        ORDER_PAY(2, "订单支付成功", "goodsorder:paysuccess", PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL),

        /**
         * 物流发货
         */
        LOGISTICS_DELIVERY(3, "物流发货", "order:delivery", PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL),

        /**
         * 物流签收 (定时任务扫物流已签收发货单投递, 一包裹一条存证)
         */
        LOGISTICS_SIGNED(4, "物流签收", "order:logistics:signed", PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL),

        /**
         * 订单确认收货 (复用交易单状态变更事件, handler 按目标态过滤)
         */
        ORDER_RECEIVE(5, "订单确认收货", "order:state:record:msg", PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL),

        /**
         * 结算打款完成
         */
        ORDER_SETTLE(6, "结算打款完成", "order:settle:done", PurseEnum.User.SUPPLIER),

        /**
         * 数字权益证书签发 (证书类型存证, 落 cert_no; 事件由审核通过同事务投递)
         */
        CERTIFICATE_ISSUE(7, "数字权益证书签发", "certificate:issued", PurseEnum.User.CHANNEL),

        /**
         * 渠道商选品 (铺货落快照后投递, 重复铺货同铺货行不重复上链)
         */
        GOODS_DISTRIBUTION(8, "渠道商选品", "goods:distribution", PurseEnum.User.CHANNEL),

        /**
         * 商品信息修改审核通过 (仅 spuUpdate 工单, bizNo=工单id 每次修改唯一)
         */
        GOODS_MODIFY(9, "商品信息修改审核通过", "goods:spu:modify:audit:pass", PurseEnum.User.SUPPLIER),

        /**
         * 渠道商结算分润入账 (复用渠道收益事件, 一订单一笔分润, bizNo=订单id 天然幂等)
         */
        CHANNEL_SETTLE(10, "渠道商结算分润入账", "finance:channel:income", PurseEnum.User.CHANNEL),

        /**
         * 门店新增会员 (会员数据集存证, bizNo=会员id+事件键幂等, 不受控免费上链)
         */
        MEMBER_REGISTER(11, "门店新增会员", "member:dataset:register", PurseEnum.User.CHANNEL),

        /**
         * 门店会员信息更新 (会员数据集存证, 档案字段有效变化时投递, bizNo=会员id+事件键幂等, 不受控免费上链)
         */
        MEMBER_UPDATE(12, "门店会员信息更新", "member:dataset:update", PurseEnum.User.CHANNEL),

        /**
         * 用户行为数据 (行为数据集存证, bizNo=行为事件标识幂等, 不受控免费上链)
         */
        BEHAVIOR_DATASET(13, "用户行为数据", "user:behavior:dataset", PurseEnum.User.CHANNEL);

        /**
         * 业务类型码
         */
        @EnumValue
        @JsonValue
        private final int code;

        /**
         * 业务类型描述 (展示用)
         */
        private final String desc;

        /**
         * 来源事件键 (MQ tag, 与 MQ.Tag 同源字面量)
         */
        private final String event;

        /**
         * 上链归属角色 (同一业务单据按角色各出一条存证记录, 归属 accountId 缺失的角色跳过)
         */
        private final List<PurseEnum.User> chainRoles;

        BizType(int code, String desc, String event, PurseEnum.User... chainRoles) {
            this.code = code;
            this.desc = desc;
            this.event = event;
            this.chainRoles = List.of(chainRoles);
        }

        /**
         * 按码解析枚举
         *
         * @param code 业务类型码
         * @return 对应枚举 (null 或未知码返回 null)
         */
        public static BizType of(Integer code) {
            if (code == null) {
                return null;
            }
            for (BizType type : values()) {
                if (type.code == code) {
                    return type;
                }
            }
            return null;
        }

        /**
         * hutool JSON 序列化输出 code 数值
         */
        @Override
        public String toJSONString() {
            return String.valueOf(code);
        }
    }

    /**
     * 链上存证状态
     *
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer>, JSONString {

        /**
         * 待上链(发送侧已落记录, 等待定时任务提交)
         */
        WAIT(1, "待上链"),

        /**
         * 上链中(已扣费待上链, 重试期间不再动账)
         */
        CHAINING(2, "上链中"),

        /**
         * 链上存证成功且节点后置状态已完成
         */
        SUCCESS(3, "已上链"),

        /**
         * 存证失败(重试超阈值, 人工介入终态, 收费记录终态时返还费用)
         */
        FAIL(4, "存证失败"),

        /**
         * 已核验(人工链上核验通过, 存证全流程终态)
         */
        VERIFIED(5, "已核验"),
        ;


        /**
         * 状态码
         */
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 根据状态码获取枚举
         *
         * @param code 状态码
         * @return 匹配的枚举, 无匹配返回 null
         */
        public static State getByCode(Integer code) {
            return Stream.of(values())
                    .filter(state -> state.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }

        /**
         * hutool JSON 序列化输出 code 数值
         *
         * @return 状态码字符串, 交由 hutool 按原始 JSON 数值输出
         */
        @Override
        public String toJSONString() {
            return getCodeStr();
        }
    }

    /**
     * 存证核验渠道码
     *
     */
    @Getter
    @AllArgsConstructor
    public enum VerifyChannel implements IEnum<Integer>, JSONString {

        /**
         * 消费者扫码 (扫码核验入口)
         */
        CONSUMER_SCAN(1, "消费者扫码"),

        /**
         * 供应商核验 (登录主体核验自己链账户记录)
         */
        SUPPLIER(2, "供应商核验"),

        /**
         * API 接口调用 (开放接口核验入口)
         */
        API_CALL(3, "API接口调用"),

        /**
         * 监管/审计通道 (平台侧核验任意记录)
         */
        PLATFORM(4, "监管审计"),

        /**
         * 渠道商核验 (登录渠道商核验自己链账户记录)
         */
        CHANNEL(5, "渠道商核验"),
        ;


        /**
         * 渠道码
         */
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 根据渠道码获取枚举
         *
         * @param code 渠道码
         * @return 匹配的枚举, 空码或无匹配返回 null
         */
        public static VerifyChannel getByCode(Integer code) {
            if (code == null) {
                return null;
            }
            return Stream.of(values())
                    .filter(channel -> channel.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }

        /**
         * hutool JSON 序列化输出 code 数值
         *
         */
        @Override
        public String toJSONString() {
            return getCodeStr();
        }
    }

    /**
     * 存证核验结果码
     *
     */
    @Getter
    @AllArgsConstructor
    public enum VerifyResult implements IEnum<Integer>, JSONString {

        /**
         * 通过 (链上回查与本地回执一致)
         */
        PASS(1, "通过"),

        /**
         * 异常拦截 (链上未查到 / hash 不一致, BI 侧统计口径称 FAIL)
         */
        FAIL(2, "异常拦截"),
        ;


        /**
         * 结果码
         */
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 根据结果码获取枚举
         *
         * @param code 结果码
         * @return 匹配的枚举, 空码或无匹配返回 null
         */
        public static VerifyResult getByCode(Integer code) {
            if (code == null) {
                return null;
            }
            return Stream.of(values())
                    .filter(result -> result.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }

        /**
         * hutool JSON 序列化输出 code 数值
         */
        @Override
        public String toJSONString() {
            return getCodeStr();
        }
    }
}
