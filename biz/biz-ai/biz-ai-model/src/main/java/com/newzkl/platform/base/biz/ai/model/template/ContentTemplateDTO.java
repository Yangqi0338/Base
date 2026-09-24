package com.newzkl.platform.base.biz.ai.model.template;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

/**
 * 内容模板持久化数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContentTemplateDTO {

    private Long id;
    private String templateCode;
    private String type;
    private String category;
    private String name;
    private String content;
    private Integer status;
    private Integer sort;
    private String remark;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
