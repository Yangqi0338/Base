package com.newzkl.platform.base.biz.ai.model.template;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 平台新增内容模板请求
 */
public record ContentTemplateCreateReq(
        /**
         * 稳定模板编码
         */
        @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Z0-9_]+") String templateCode,
        /**
         * 模板类型
         */
        @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Z0-9_]+") String type,
        /**
         * 单个使用场景代码，空值视为 GENERAL
         */
        @Size(max = 64) @Pattern(regexp = "[A-Z0-9_]*") String category,
        /**
         * 运营展示名称
         */
        @NotBlank @Size(max = 128) String name,
        /**
         * 模板正文
         */
        @NotBlank @Size(max = 10000) String content,
        /**
         * 排序值
         */
        @Min(0) Integer sort,
        /**
         * 运营备注
         */
        @Size(max = 255) String remark) {
}
