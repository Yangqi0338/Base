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
 *
 * <p>插件间共享的存证契约枚举 (先例同 {@link com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum}):
 * 生产端 plugin-blockchain 落库/路由/上链/事件投递, 消费端 plugin-bi 统计镜像共用一份码表, 加码只需改此处</p>
 *
 * <p>MQ 通道注意: MQUtil 收发走 hutool JSONUtil (不识别 Jackson @JsonValue),
 * 需要 code 数值线上格式的枚举须同时实现 {@link JSONString} 输出 code</p>
 */
public class BlockchainEnum {

    /**
     * 存证业务类型
     *
     * <p>记录上唯一的节点判别字段, 枚举同时持有来源事件键, 与 event 的关联
     * 在此一处维护——路由与幂等键均由 bizType 反查 event 推导。
     * event 为与 MQ.Tag 同源的字面量: core-model 定位最底层模型不依赖 core-mq-model,
     * 改 tag 常量值时须同步本枚举</p>
     *
     * <p>账户注册事件按 identity 细分为供应商/渠道商两个码, 故同事件对应多码 (预埋说明)</p>
     */
    @Getter
    public enum BizType implements JSONString {

        /**
         * 商品审核通过
         * @ext 受区块链配置管控, 开关字段 BlockchainConfigVO.spuAudit; 上链归属仅供应商一条
         */
        GOODS_AUDIT(1, "商品审核通过", "goods:spu:audit:pass", PurseEnum.User.SUPPLIER),

        /**
         * 订单支付成功
         * @ext 受区块链配置管控, 开关字段 BlockchainConfigVO.orderPay; 供应商/渠道商/客户各出一条存证
         */
        ORDER_PAY(2, "订单支付成功", "goodsorder:paysuccess",
                PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL, PurseEnum.User.MEMBER),

        /**
         * 物流发货 (供应商提交发货物流信息事件, handler 未落地先预埋: 事件 tag 已定, 处理器待业务实现)
         * @ext 受区块链配置管控, 开关字段 BlockchainConfigVO.logisticsDelivery; 供应商/渠道商/客户各出一条存证
         */
        LOGISTICS_DELIVERY(3, "物流发货", "order:delivery",
                PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL, PurseEnum.User.MEMBER);

        /**
         * 业务类型码
         *
         * @ext 序列化/落库使用数值码, 而非枚举名
         */
        @EnumValue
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
         *
         * @ext 复用钱包账户口径 PurseEnum.User, 其 code 即存证记录 account_type;
         *      存证幂等键相应为 bizType+bizNo+account_type 三元组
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
         *
         * @return 类型码字符串, 交由 hutool 按原始 JSON 数值输出
         */
        @Override
        public String toJSONString() {
            return String.valueOf(code);
        }
    }

    /**
     * 链上存证状态
     *
     * <p>存证记录表(block_evidence)与业务冗余列(如交易单 evidence_state)同值域;
     * 生命周期: WAIT(待上链) → 任务扣费段 → CHAINING(上链中, 已扣费) → 任务上链段 →
     * SUCCESS(链上已存证且业务表冗余已写) → 人工链上核验 → VERIFIED(已核验, 全流程终态);
     * 上链处理失败 → 重试计数(留 CHAINING, 重试零动账), 超限置 FAIL(终态并返还费用);
     * 扣费段余额不足直接 FAIL(钱未动不返还)</p>
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer>, JSONString {

        /**
         * 待上链(发送侧已落记录, 等待定时任务提交)
         */
        WAIT(1, "待上链"),

        /**
         * 链上存证成功且节点后置状态已完成
         */
        SUCCESS(2, "已上链"),

        /**
         * 上链中(已扣费待上链, 重试期间不再动账)
         */
        CHAINING(3, "上链中"),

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
         *
         * @ext 序列化为数值码而非枚举名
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
     * <p>plugin-blockchain 核验入口按登录身份解析后随 {@code BlockchainVerifyEvent} 投递,
     * plugin-bi 消费侧同值域; 1/3 渠道入口(扫码/API)落地后启用</p>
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
        ;


        /**
         * 渠道码
         *
         * @ext 序列化为数值码而非枚举名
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
         * @return 渠道码字符串, 交由 hutool 按原始 JSON 数值输出
         */
        @Override
        public String toJSONString() {
            return getCodeStr();
        }
    }

    /**
     * 存证核验结果码
     *
     * <p>plugin-blockchain 核验入口逐次投递 {@code BlockchainVerifyEvent}, 通过/拦截同 tag,
     * 消费侧 plugin-bi 按码分流统计口径</p>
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
         *
         * @ext 序列化为数值码而非枚举名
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
         *
         * @return 结果码字符串, 交由 hutool 按原始 JSON 数值输出
         */
        @Override
        public String toJSONString() {
            return getCodeStr();
        }
    }
}
