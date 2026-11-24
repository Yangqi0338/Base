package com.newzkl.platform.base.biz.ai.model.template;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 提示词模板数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromptTemplateDTO {

    private Long id;
    private String templateCode;
    private String type;
    private List<String> sceneCodes;
    private AiEnum.PromptCategory category;
    private String name;
    private String subtitle;
    private String content;
    private List<String> imageUrls;
    private List<PromptTemplateVideoVO> videos;
    private CommonEnum.YesOrNo status;
    private Integer sort;
    private String remark;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
