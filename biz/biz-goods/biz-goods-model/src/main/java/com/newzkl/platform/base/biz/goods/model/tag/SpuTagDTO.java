package com.newzkl.platform.base.biz.goods.model.tag;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * SPU 当前标签结果
 */
@Data
public class SpuTagDTO {
    /**
     * 平台原始商品主键
     */
    private Long spuId;
    /**
     * 标签定义
     */
    private SpuTagDefinition tagCode;
    /**
     * 生效时间
     */
    private LocalDateTime effectiveTime;
    /**
     * 失效时间
     */
    private LocalDateTime expireTime;
    /**
     * 最近判定时间
     */
    private LocalDateTime evaluatedTime;
    /**
     * 发货天数，仅发货时效标签使用
     */
    private Integer deliveryDays;
}
