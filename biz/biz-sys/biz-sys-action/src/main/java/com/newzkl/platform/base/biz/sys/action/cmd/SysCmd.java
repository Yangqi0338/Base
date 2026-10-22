package com.newzkl.platform.base.biz.sys.action.cmd;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * sys 域 controller 入参命令集
 *
 * @author KC
 */
public class SysCmd {

    /**
     * 单 ID 入参
     *
     * @author KC
     */
    @Data
    public static class ID implements Serializable {

        /**
         * 主键 ID
         */
        @NotNull(message = "id?")
        private Long id;
    }

    /**
     * 单字符串入参
     *
     * <p>用于 {@code /ocrIdentify} 传身份证图片 URL。</p>
     *
     * @author KC
     */
    @Data
    public static class StringObj implements Serializable {

        /**
         * 字符串值 (身份证图片 URL)
         */
        private String string;
    }
}
