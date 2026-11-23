package com.newzkl.platform.base.biz.ai.model.template;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 平台新增提示词模板请求
 */
@Data
@NoArgsConstructor
public class PromptTemplateCreateReq {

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
     * 提示词分类
     */
    @NotNull
    private AiEnum.PromptCategory category;

    /**
     * 提示词标题
     */
    @NotBlank
    @Size(max = 15)
    private String name;

    /**
     * 提示词副标题
     */
    @NotBlank
    @Size(max = 50)
    private String subtitle;

    /**
     * 提示词描述
     */
    @NotBlank
    @Size(max = 800)
    private String content;

    /**
     * 关联素材图片地址列表
     */
    private List<@NotBlank @Size(max = 512) String> imageUrls;

    /**
     * 关联素材视频列表
     */
    @Valid
    private List<PromptTemplateVideoVO> videos;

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
