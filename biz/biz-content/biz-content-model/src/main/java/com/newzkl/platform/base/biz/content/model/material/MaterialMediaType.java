package com.newzkl.platform.base.biz.content.model.material;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 素材媒体类型
 *
 * <p>图片与视频共用一张素材表, 以此字段区分展示形态与校验规则</p>
 *
 * @author Reach
 */
@Getter
@AllArgsConstructor
public enum MaterialMediaType implements IEnum<Integer> {

    /** 图片 */
    IMAGE(0, "图片"),
    /** 视频 */
    VIDEO(1, "视频"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;

    /**
     * 按码值取枚举
     *
     * @param code 媒体类型码
     * @return 匹配枚举, 未匹配返回 null
     */
    public static MaterialMediaType getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}