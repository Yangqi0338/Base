package com.newzkl.platform.base.biz.content.model.material;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 素材来源
 *
 * <p>只描述素材进入素材库的入口; 是否属于商品短视频/项目视频等业务由
 * {@link MaterialBizType} 区分, 二者正交</p>
 *
 * @author Reach
 */
@Getter
@AllArgsConstructor
public enum MaterialSource implements IEnum<Integer> {

    /** 供应商本地上传 */
    LOCAL(0, "本地上传"),
    /** AI 生成结果入库 */
    AI(1, "AI生成"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;

    /**
     * 按码值取枚举
     *
     * @param code 来源码
     * @return 匹配枚举, 未匹配返回 null
     */
    public static MaterialSource getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}