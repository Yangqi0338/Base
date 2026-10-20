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
 * <p>用于区分素材进入素材库的业务入口: 本地上传、AI 生成、商品短视频;
 * 媒体类型不因来源而变, 短视频固定为 VIDEO</p>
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
    /** 商品短视频入口上传 */
    SPU_VIDEO(2, "商品短视频"),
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