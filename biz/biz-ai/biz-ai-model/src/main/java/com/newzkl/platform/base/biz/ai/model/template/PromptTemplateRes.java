package com.newzkl.platform.base.biz.ai.model.template;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 平台提示词模板查询结果
 */
@Data
public class PromptTemplateRes {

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
     * 提示词分类
     */
    private AiEnum.PromptCategory category;
    /**
     * 提示词标题
     */
    private String name;
    /**
     * 提示词副标题
     */
    private String subtitle;
    /**
     * 提示词描述
     */
    private String content;
    /**
     * 关联素材图片地址列表
     */
    private List<String> imageUrls;
    /**
     * 关联素材视频列表
     */
    private List<PromptTemplateVideoVO> videos;
    /**
     * 启用状态
     */
    private CommonEnum.YesOrNo status;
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
