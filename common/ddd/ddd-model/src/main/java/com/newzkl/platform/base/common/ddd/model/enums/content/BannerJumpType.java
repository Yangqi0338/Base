package com.newzkl.platform.base.common.ddd.model.enums.content;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 轮播图跳转类型
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum BannerJumpType implements IEnum<Integer> {

    /** 讲师详情 */
    LECTURER_DETAIL(1, "讲师详情"),
    /** 课程详情 */
    COURSE_DETAIL(2, "课程详情"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;

    /**
     * 按编码取枚举
     *
     * @param code 类型码
     * @return 匹配枚举, 未匹配返回 null
     */
    public static BannerJumpType getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
