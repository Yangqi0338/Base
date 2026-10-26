package com.newzkl.platform.base.biz.content.model.material;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 素材业务类型
 *
 * <p>用于区分「带业务的素材」与普通素材; 普通素材该字段为空</p>
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum MaterialBizType implements IEnum<Integer> {

    /** 商品短视频 */
    SPU_VIDEO(1, "商品短视频", CommonEnum.YesOrNo.NO),
    /** 项目视频 */
    PROJECT_VIDEO(2, "项目视频"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;
    private final CommonEnum.YesOrNo checkSource;

    MaterialBizType(Integer code, String value) {
        this.code = code;
        this.value = value;
        this.checkSource = CommonEnum.YesOrNo.YES;
    }

    /**
     * 按编码取枚举
     *
     * @param code 类型码
     * @return 匹配枚举, 未匹配返回 null
     */
    public static MaterialBizType getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
