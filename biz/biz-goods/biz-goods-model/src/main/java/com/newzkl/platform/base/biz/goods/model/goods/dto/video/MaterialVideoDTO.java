package com.newzkl.platform.base.biz.goods.model.goods.dto.video;

import lombok.Data;

/**
 * 商品短视频素材 DTO
 *
 * <p>商品域读取素材域 SPU 短视频关联的跨域映射, 只保留回显所需字段</p>
 *
 * @author KC
 */
@Data
public class MaterialVideoDTO {

    /**
     * 素材主键
     */
    private Long id;

    /**
     * 素材业务号
     */
    private String materialNo;

    /**
     * 素材展示名
     */
    private String name;

    /**
     * 视频地址
     */
    private String url;

    /**
     * 封面地址
     */
    private String coverUrl;

    /**
     * 视频时长
     *
     * @ext 单位毫秒
     */
    private Integer durationMs;

    /**
     * 顺序
     */
    private Integer sort;
}
