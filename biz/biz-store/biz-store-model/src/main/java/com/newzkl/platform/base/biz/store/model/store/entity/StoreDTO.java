package com.newzkl.platform.base.biz.store.model.store.entity;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;

/**
* 门店
* @author fang
*/
@Data
public class StoreDTO extends BaseDTO {
    /**
     * 门店名称
     */
    private String name;
    /**
     *
     */
    private String logo;
    /**
     * 地址
     */
    private String address;

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 样式code
     */
    private String styleCode;

    /**
     * 门店分类
     */
    private Long categoryId;

    /**
     * 额外信息
     */
    private StoreExtInfo extInfo;
}