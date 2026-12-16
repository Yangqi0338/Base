package com.newzkl.platform.base.common.ddd.model.vo;

import java.util.List;

/** 单实例发号时检查已用号码，号码包含 U 前缀。 */
public interface MemberNoStock {
    List<String> available(List<String> candidates);

    /** 出队时再次检查，防止定时修补或规则变化后重复发放。 */
    default boolean tryTake(String memberNo) {
        return true;
    }
}
