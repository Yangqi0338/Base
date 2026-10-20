package com.newzkl.platform.base.biz.content.facade.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 商品短视频跨域视图
 *
 * <p>供商品域回显 SPU 绑定的短视频, 字段取自素材库与关联顺序</p>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialVideoVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 素材主键 */
    private Long id;

    /** 素材业务号 */
    private String materialNo;

    /** 素材展示名 */
    private String name;

    /** 视频地址 */
    private String url;

    /** 封面地址 */
    private String coverUrl;

    /** 视频时长(毫秒) */
    private Integer durationMs;

    /** 顺序 */
    private Integer sort;
}
