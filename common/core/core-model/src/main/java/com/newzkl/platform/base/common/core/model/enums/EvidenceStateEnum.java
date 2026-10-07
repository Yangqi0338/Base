package com.newzkl.platform.base.common.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.stream.Stream;

/**
 * 链上存证状态
 *
 * <p>存证记录表(block_evidence)与业务冗余列(如交易单 evidence_state)同值域;
 * 生命周期: WAIT(待上链) → SUCCESS(链上已存证且业务表冗余已写, 终态);
 * 处理失败 → 重试计数, 超限置 FAIL(人工介入终态), 未超限保持 WAIT 下轮重试</p>
 *
 * @author noah
 */
@Getter
@AllArgsConstructor
public enum EvidenceStateEnum implements IEnum<Integer> {

    /**
     * 待上链(发送侧已落记录, 等待定时任务提交)
     */
    WAIT(1, "待上链"),

    /**
     * 链上存证成功且节点后置(业务表冗余)已同事务落库, 存证全流程终态
     */
    SUCCESS(2, "已上链"),

    /**
     * 存证失败(重试超阈值, 人工介入终态)
     */
    FAIL(3, "存证失败");

    /**
     * 状态码(落库值)
     *
     * @ext @EnumValue 落数值码而非枚举名; @JsonValue 序列化为数值码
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
    public static EvidenceStateEnum getByCode(Integer code) {
        return Stream.of(values())
                .filter(state -> state.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
