package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 开店入参
 *
 * @author KC
 */
@Data
public class StoreRegisterReq implements Serializable {

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 门店类型
     */
    private Long storeType;

    /**
     * 门店名称
     */
    private String storeName;

    /**
     * 门店地址
     */
    private String address;

    /**
     * 负责人名称
     */
    private String contactName;

    /**
     * 联系方式
     */
    private String contactPhone;

    /**
     * 无参构造
     */
    public StoreRegisterReq() {
    }

    /**
     * 按渠道商ID构造
     *
     * @param channelId 渠道商ID
     */
    public StoreRegisterReq(Long channelId) {
        this.channelId = channelId;
    }
}
