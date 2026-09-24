package com.newzkl.platform.base.biz.store.model.store.entity;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;

import java.time.LocalDateTime;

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
     * 门店类型
     */
    private Long type;

    /**
     * 商品id集合
     */
    @JsonUnwrapped
    private StoreStyleInfo styleInfo;

    /**
     * 信息
     */
    private StoreInfo info;
}