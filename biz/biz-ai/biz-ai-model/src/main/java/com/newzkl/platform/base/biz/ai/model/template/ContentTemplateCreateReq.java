package com.newzkl.platform.base.biz.ai.model.template;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 平台新增内容模板请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContentTemplateCreateReq {

    /**
     * 模板主键
     * @ext 为空表示新增，非空表示编辑既有模板
     */
    private Long id;

    /**
     * 稳定模板编码
     */
    @NotBlank
    @Size(max = 64)
    private String templateCode;

    /**
     * 模板类型
     */
    @NotBlank
    @Size(max = 64)
    private String type;

    /**
     * 关联的 AI 使用场景代码集合
     */
    @NotEmpty
    private List<@NotBlank @Size(max = 64) String> sceneCodes;

    /**
     * 运营展示名称
     */
    @NotBlank
    @Size(max = 15)
    private String name;

    /**
     * 模板正文
     */
    @NotBlank
    @Size(max = 300)
    private String content;

    /**
     * 排序值
     */
    @Min(0)
    private Integer sort;

    /**
     * 运营备注
     */
    @Size(max = 255)
    private String remark;
}