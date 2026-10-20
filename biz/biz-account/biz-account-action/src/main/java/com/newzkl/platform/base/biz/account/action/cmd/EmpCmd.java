package com.newzkl.platform.base.biz.account.action.cmd;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;

/**
 * 员工接口入参命令集
 *
 * @author KC
 */
public class EmpCmd {

    /**
     * Excel 地址入参
     *
     * @author KC
     */
    @Data
    public static class ExcelUrl implements Serializable {

        /**
         * Excel 文件地址
         */
        @NotEmpty(message = "文件地址不能为空")
        private String string;
    }
}
