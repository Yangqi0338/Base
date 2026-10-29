package com.newzkl.platform.base.biz.content.model.res;

import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 素材查询结果
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialRes {

    /**
     * 素材主键
     * @ext 商品短视频绑定到 SPU 时以该主键作为 videoId
     */
    private Long id;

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
    private String businessKeyStr;

    /**
     * 素材展示名
     */
    private String name;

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
}