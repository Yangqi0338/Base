package com.newzkl.platform.base.biz.store.model.res;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.biz.store.model.dto.StoreStyleInfo;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

/**
 * 门店
 * @author fang
 */
@Data
public class StoreRes extends BaseRes {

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
     * 门店分类id
     */
    private Long categoryId;

    /**
     * 总客户数
     */
    private Integer totalCustomers;

    /**
     * 商品席位
     */
    private Integer goodsSlot;

    /**
     * 剩余商品席位
     */
    private Integer leftGoodsSlot;

    /**
     * 样式code
     */
    private String styleCode;

    /**
     * 额外信息
     */
    @JsonUnwrapped
    private StoreExtInfo extInfo;

    /**
     * 粉丝数量（门店账户的粉丝）
     */
    private Integer fanNumber;

    /**
     * 门店销量, 取 BI 回写的历史累计真实销量
     */
    private Long storeSaleNum;

    public Long getType(){
        return categoryId;
    }

    public String getTypeName(){
        if (extInfo == null) { return ""; }
        return extInfo.getCategoryName();
    }

}