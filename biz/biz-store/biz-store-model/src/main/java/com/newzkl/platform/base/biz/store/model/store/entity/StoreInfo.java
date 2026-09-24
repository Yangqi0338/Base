package com.newzkl.platform.base.biz.store.model.store.entity;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;

/**
* 门店
* @author fang
*/
@Data
public class StoreInfo extends BaseDTO {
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
     * 样板店ID
     */
    private Long modelShopId;
    /**
     * 是否是样板店
     */
    private Integer isModelShop;

    /**
     * 样式code
     */
    private String styleCode;

    /**
     * 门店类型名称
     */
    private String typeName;

    /**
     * 样式内容
     */
    private String styleContent;

    /**
     * 商品id集合
     */
    private String goodsIdListStr;

    /**
     * 预览图
     */
    private String previewImage;

    /**
     * 样式名称
     */
    private String styleName;



    /**
     * 负责人名称
     */
    private String contactName;

    /**
     * 联系方式
     */
    private String contactPhone;
}