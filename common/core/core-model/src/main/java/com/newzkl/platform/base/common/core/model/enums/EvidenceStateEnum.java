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
 * 生命周期: WAIT(待上链) → 任务扣费段 → CHAINING(上链中, 已扣费) → 任务上链段 →
 * SUCCESS(链上已存证且业务表冗余已写) → 人工链上核验 → VERIFIED(已核验, 全流程终态);
 * 上链处理失败 → 重试计数(留 CHAINING, 重试零动账), 超限置 FAIL(终态并返还费用);
 * 扣费段余额不足直接 FAIL(钱未动不返还)</p>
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
    public static EvidenceStateEnum getByCode(Integer code) {
        return Stream.of(values())
                .filter(state -> state.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
