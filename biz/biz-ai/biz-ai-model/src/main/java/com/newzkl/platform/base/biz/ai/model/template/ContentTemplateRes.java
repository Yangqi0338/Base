package com.newzkl.platform.base.biz.ai.model.template;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 平台内容模板查询结果
 */
@Data
public class ContentTemplateRes {

    /**
     * 模板主键
     */
    private Long id;
    /**
     * 稳定模板编码
     */
    private String templateCode;
    /**
     * 模板类型
     */
    private String type;
    /**
     * 单个使用场景代码
     */
    private List<String> sceneCodes;
    /**
     * 运营展示名称
     */
    private String name;
    /**
     * 模板正文
     */
    private String content;
    /**
     * 启用状态
     */
    private Integer status;
    /**
     * 排序值
     */
    private Integer sort;
    /**
     * 运营备注
     */
    private String remark;
    /**
     * 编辑版本
     */
    private Integer version;
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
