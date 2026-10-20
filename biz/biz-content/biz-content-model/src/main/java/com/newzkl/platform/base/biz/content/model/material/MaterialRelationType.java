package com.newzkl.platform.base.biz.content.model.material;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 素材关联业务类型
 *
 * <p>一条素材或外部素材地址可被多个业务对象引用, 以本枚举区分业务域;
 * 当前覆盖商品短视频与项目视频, 后续轮播图/专区背景图等按需扩展</p>
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum MaterialRelationType implements IEnum<Integer> {

    /** 商品短视频: 素材库短视频绑定 SPU */
    SPU_SHORT_VIDEO(1, "商品短视频"),
    /** 项目视频: 项目绑定视频地址 */
    PROJECT_VIDEO(2, "项目视频"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;

    /**
     * 按码值取枚举
     *
     * @param code 类型码
     * @return 匹配枚举, 未匹配返回 null
     */
    public static MaterialRelationType getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
