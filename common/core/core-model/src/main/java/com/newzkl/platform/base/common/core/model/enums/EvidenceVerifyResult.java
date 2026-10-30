package com.newzkl.platform.base.common.core.model.enums;

import cn.hutool.json.JSONString;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.stream.Stream;

/**
 * 存证核验结果码
 *
 * <p>plugin-blockchain 核验入口逐次投递 {@code BlockchainVerifyEvent}, 通过/拦截同 tag,
 * 消费侧 plugin-bi 按码分流统计口径</p>
 */
@Getter
@AllArgsConstructor
public enum EvidenceVerifyResult implements IEnum<Integer>, JSONString {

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
    public static EvidenceVerifyResult getByCode(Integer code) {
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
     * <p>MQUtil 收发走 hutool JSONUtil (不识别 Jackson @JsonValue),
     * 不实现本方法线上格式会退化为枚举名, 与 Integer 时期的数值码契约断裂</p>
     *
     * @return 结果码字符串, 交由 hutool 按原始 JSON 数值输出
     */
    @Override
    public String toJSONString() {
        return getCodeStr();
    }
}
