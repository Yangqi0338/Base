package com.newzkl.platform.base.biz.store.model.store.entity;

import lombok.Data;

/**
* 门店
* @author fang
*/
@Data
public class StoreExtInfo {

    /**
     * 门店分类名称
     */
    private String categoryName;

    /**
     * 负责人名称
     */
    private String contactName;

    /**
     * 联系方式
     */
    private String contactPhone;
}