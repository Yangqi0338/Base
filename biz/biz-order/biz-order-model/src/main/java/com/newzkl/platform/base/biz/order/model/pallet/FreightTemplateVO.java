package com.newzkl.platform.base.biz.order.model.pallet;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 运费模板 VO
 *
 * @author KC
 */
@Data
public class FreightTemplateVO {
    /**
     * ID
     */
    private Long id;
    /**
     * 账号ID
     */
    private Long accountId;
    /**
     * 名称
     */
    private String name;
    /**
     * 是否包邮 0：不包邮  1：包邮
     */
    private Integer freePost;
    /**
     * 计价方式 1:按件数 2:按重量 3:按体积
     */
    private Integer pricingManner;
    /**
     * 是否指定条件包邮 0:否 1:是
     */
    private Integer isFreePostCondition;
    /**
     * 是否默认模板
     */
    private Integer isDefault;
    /**
     * 包邮条件
     */
    private FreePostConditionVO freePostCondition;
    /**
     * 地区运费规则
     */
    private List<RegionVO> regionSpec;
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}