package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 单个标签维护项
 */
@Data
public class GoodsTagMaintainItem implements Serializable {
    /**
     * 平台原始商品主键
     */
    private Long spuId;
    /**
     * 稳定标签编码
     */
    private String tagCode;
    /**
     * 是否命中
     */
    private Boolean hit;
    /**
     * 生效时间
     */
    private LocalDateTime effectiveTime;
    /**
     * 失效时间
     */
    private LocalDateTime expireTime;
}
