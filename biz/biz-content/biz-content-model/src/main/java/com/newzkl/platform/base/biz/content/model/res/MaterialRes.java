package com.newzkl.platform.base.biz.content.model.res;

import com.newzkl.platform.base.biz.content.model.vo.MaterialRelationExpandVO;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 素材查询结果
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialRes extends BaseRes {

    /**
     * 素材业务号
     */
    private String materialNo;

    /**
     * 媒体类型
     */
    private MaterialEnum.MediaType mediaType;

    /**
     * 素材来源
     */
    private MaterialEnum.Source source;

    /**
     * 素材业务类型
     * @ext 普通素材为空
     */
    private MaterialEnum.BizType bizType;

    /**
     * 关联业务主键串
     * @ext 逗号拼接; bizType 非空时由关联表回填, 普通素材为空
     */
    private List<String> businessKey;

    /**
     * 首条素材关系扩展
     * @ext 有 bizType 时按关系 sort/id 升序取首条，普通素材为空，无关系时为空对象
     */
    @JsonUnwrapped
    private MaterialRelationExpandVO expandVO;

    /**
     * 素材展示名
     */
    private String name;

    /**
     * 素材描述
     */
    private String description;

    /**
     * 审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 审核通过时间
     */
    private LocalDateTime auditTime;

    /**
     * 最后拒绝原因
     */
    private String lastRefuseReason;

    /**
     * 素材地址
     * @ext 平台存储的公网地址, 前端直接用于预览与下载
     */
    private String url;

    /**
     * 文件格式
     */
    private String format;

    /**
     * 文件大小(字节)
     */
    private Long sizeBytes;

    /**
     * 宽(像素)
     */
    private Integer width;

    /**
     * 高(像素)
     */
    private Integer height;

    /**
     * 视频时长(毫秒)
     * @ext 图片为空
     */
    private Integer durationMs;

    /**
     * 视频封面地址
     * @ext 图片为空
     */
    private String coverUrl;

    /**
     * 上传时间
     */
    private LocalDateTime uploadTime;

    /**
     * 所属文件夹
     */
    private Long folderId;

    /**
     * 使用场景
     */
    private AiEnum.PromptCategory scene;

    /**
     * 首个关联商品
     * @ext 按关系 sort/id 升序取首条, 普通素材取商品引用关系; 无关联为空
     */
    private SpuSimpleVO firstSpu;
}