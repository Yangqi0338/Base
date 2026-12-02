package com.newzkl.platform.base.common.ddd.model.enums.content;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 素材枚举
 */
public class MaterialEnum {
    /**
     * 素材业务类型
     *
     * <p>用于区分「带业务的素材」与普通素材; 普通素材该字段为空</p>
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum BizType implements IEnum<Integer> {

        /** 商品短视频 */
        SPU_VIDEO(1, "商品短视频", CommonEnum.YesOrNo.NO),
        /** 项目视频 */
        PROJECT_VIDEO(2, "项目视频"),
        /**
         * 商品引用的普通素材
         * <p>仅作关系类型: 商品选用已有普通素材时挂在原素材上, 素材本身 bizType 仍为空</p>
         */
        SPU_MATERIAL(3, "商品引用素材"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
        private final CommonEnum.YesOrNo checkSource;

        BizType(Integer code, String value) {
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
        public static BizType getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 素材来源
     *
     * <p>只描述素材进入素材库的入口; 是否属于商品短视频/项目视频等业务由
     * {@link BizType} 区分, 二者正交</p>
     *
     * @author Reach
     */
    @Getter
    @AllArgsConstructor
    public enum Source implements IEnum<Integer> {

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
         * 按编码取枚举
         *
         * @param code 来源码
         * @return 匹配枚举, 未匹配返回 null
         */
        public static Source getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 素材媒体类型
     *
     * <p>以此字段区分图片与视频的展示形态与校验规则</p>
     *
     * @author Reach
     */
    @Getter
    @AllArgsConstructor
    public enum MediaType implements IEnum<Integer> {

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
         * 按编码取枚举
         *
         * @param code 媒体类型码
         * @return 匹配枚举, 未匹配返回 null
         */
        public static MediaType getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 素材使用场景
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum Scene implements IEnum<Integer> {

        /** 产品演示 */
        PRODUCT_DEMO(1, "产品演示"),
        /** 信任背书 */
        TRUST_ENDORSEMENT(2, "信任背书"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按编码取枚举
         *
         * @param code 场景码
         * @return 匹配枚举, 未匹配返回 null
         */
        public static Scene getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
