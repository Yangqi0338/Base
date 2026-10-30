package com.newzkl.platform.base.common.core.model.enums;

import cn.hutool.json.JSONString;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.stream.Stream;

/**
 * 存证核验渠道码
 *
 * <p>plugin-blockchain 核验入口按登录身份解析后随 {@code BlockchainVerifyEvent} 投递,
 * plugin-bi 消费侧同值域; 1/3 渠道入口(扫码/API)落地后启用</p>
 */
@Getter
@AllArgsConstructor
public enum EvidenceVerifyChannel implements IEnum<Integer>, JSONString {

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
    public static EvidenceVerifyChannel getByCode(Integer code) {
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
     * <p>MQUtil 收发走 hutool JSONUtil (不识别 Jackson @JsonValue),
     * 不实现本方法线上格式会退化为枚举名, 与 Integer 时期的数值码契约断裂</p>
     *
     * @return 渠道码字符串, 交由 hutool 按原始 JSON 数值输出
     */
    @Override
    public String toJSONString() {
        return getCodeStr();
    }
}
