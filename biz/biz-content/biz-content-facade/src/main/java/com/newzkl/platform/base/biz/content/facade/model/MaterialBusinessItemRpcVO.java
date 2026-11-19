package com.newzkl.platform.base.biz.content.facade.model;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 素材业务分页项
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialBusinessItemRpcVO extends BaseRes {

    /** 素材业务号 */
    private String materialNo;

    /** 媒体类型 */
    private MaterialEnum.MediaType mediaType;

    /** 素材来源 */
    private MaterialEnum.Source source;

    /** 素材业务类型 */
    private MaterialEnum.BizType bizType;

    /** 关联业务主键 */
    private List<String> businessKey;

    /** 素材展示名 */
    private String name;

    /** 素材描述 */
    private String description;

    /** 审核状态 */
    private AuditEnum.State auditState;

    /** 审核通过时间 */
    private LocalDateTime auditTime;

    /** 最后拒绝原因 */
    private String lastRefuseReason;

    /** 素材地址 */
    private String url;

    /** 文件格式 */
    private String format;

    /** 文件大小(字节) */
    private Long sizeBytes;

    /** 宽(像素) */
    private Integer width;

    /** 高(像素) */
    private Integer height;

    /** 视频时长(毫秒) */
    private Integer durationMs;

    /** 视频封面地址 */
    private String coverUrl;

    /** 上传时间 */
    private LocalDateTime uploadTime;

    /**
     * 关联商品
     * @ext 平展输出 code/name/img/id，无关联时为空对象
     */
    @JsonUnwrapped(prefix = "spu")
    private SpuSimpleRpcVO spu;
}
