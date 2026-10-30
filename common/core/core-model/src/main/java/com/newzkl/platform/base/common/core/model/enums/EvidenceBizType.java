package com.newzkl.platform.base.common.core.model.enums;

import cn.hutool.json.JSONString;
import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.Getter;

/**
 * 存证业务类型
 *
 * <p>插件间共享的存证契约枚举 (先例同 {@link EvidenceStateEnum}): 生产端 plugin-blockchain
 * 落库/路由/上链 meta、消费端 plugin-bi 统计镜像共用一份码表, 加码只需改此处</p>
 *
 * <p>记录上唯一的节点判别字段, 枚举同时持有来源事件键, 与 event 的关联
 * 在此一处维护——路由与幂等键均由 bizType 反查 event 推导。
 * event 为与 MQ.Tag 同源的字面量: core-model 定位最底层模型不依赖 core-mq-model,
 * 改 tag 常量值时须同步本枚举</p>
 *
 * <p>账户注册事件按 identity 细分为供应商/渠道商两个码, 故同事件对应多码 (预埋说明)</p>
 */
@Getter
public enum EvidenceBizType implements JSONString {

    /**
     * 商品审核通过
     * @ext 受区块链配置管控, 开关字段 BlockchainConfigVO.spuAudit
     */
    GOODS_AUDIT(1, "商品审核通过", "goods:spu:audit:pass"),

    /**
     * 订单支付成功
     * @ext 受区块链配置管控, 开关字段 BlockchainConfigVO.orderPay
     */
    ORDER_PAY(2, "订单支付成功", "goodsorder:paysuccess"),

    /**
     * 物流发货 (供应商提交发货物流信息事件, handler 未落地先预埋: 事件 tag 已定, 处理器待业务实现)
     * @ext 受区块链配置管控, 开关字段 BlockchainConfigVO.logisticsDelivery
     */
    LOGISTICS_DELIVERY(3, "物流发货", "order:delivery");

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

    EvidenceBizType(int code, String desc, String event) {
        this.code = code;
        this.desc = desc;
        this.event = event;
    }

    /**
     * 按码解析枚举
     *
     * @param code 业务类型码
     * @return 对应枚举 (null 或未知码返回 null)
     */
    public static EvidenceBizType of(Integer code) {
        if (code == null) {
            return null;
        }
        for (EvidenceBizType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }

    /**
     * hutool JSON 序列化输出 code 数值
     *
     * <p>MQUtil 收发走 hutool JSONUtil (不识别 Jackson @JsonValue),
     * 不实现本方法线上格式会退化为枚举名, 与 Integer 时期的数值码契约断裂</p>
     *
     * @return 类型码字符串, 交由 hutool 按原始 JSON 数值输出
     */
    @Override
    public String toJSONString() {
        return String.valueOf(code);
    }
}
