package com.newzkl.platform.base.common.ddd.model.enums.sys;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 文件夹枚举
 *
 * @author KC
 */
public class FolderEnum {

    /**
     * 文件夹业务类型
     *
     * <p>标识文件夹归属的业务; 每个账号每种类型懒建一个默认文件夹</p>
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {

        /** 素材库 */
        MATERIAL(1, "素材库", "未分组"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
        /**
         * 默认文件夹名称
         */
        private final String defaultName;

        /**
         * 按编码取枚举
         *
         * @param code 类型码
         * @return 匹配枚举, 未匹配返回 null
         */
        public static Type getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
