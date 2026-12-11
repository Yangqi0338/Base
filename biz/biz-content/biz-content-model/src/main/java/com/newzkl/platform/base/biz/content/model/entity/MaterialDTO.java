package com.newzkl.platform.base.biz.content.model.entity;

import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 素材持久化数据
 *
 * <p>素材库统一承载图片与视频, 与生成任务只通过来源业务号弱关联</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDTO extends BaseDTO {

    /**
     * 素材业务号
     */
    private String materialNo;

    /**
     * 账号 ID
     * @ext 素材隔离键, 一切读写条件都带此字段
     */
    private Long accountId;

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
     * @ext 带业务素材才有值; 普通素材为空
     */
    private MaterialEnum.BizType bizType;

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
     * 审核完成时间
     */
    private LocalDateTime auditTime;

    /**
     * 最后拒绝原因
     */
    private String lastRefuseReason;

    /**
     * 素材地址
     */
    private String url;

    /**
     * 文件格式
     */
    private String format;

    /**
     * 文件大小(字节)
     * @ext 以服务端回读结果为准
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
     * 来源业务号
     * @ext AI 来源时存生成任务号, 本地上传为空
     */
    private String sourceBizNo;

    /**
     * 所属文件夹
     */
    private Long folderId;

    /**
     * 使用场景
     */
    private AiEnum.PromptCategory scene;
}