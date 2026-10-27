package com.newzkl.platform.base.biz.content.model.banner.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 轮播图业务类型
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum BannerBizType implements IEnum<Integer> {

    /** 讲师课程 */
    LECTURER_COURSE(1, "讲师课程"),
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
    public static BannerBizType getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
