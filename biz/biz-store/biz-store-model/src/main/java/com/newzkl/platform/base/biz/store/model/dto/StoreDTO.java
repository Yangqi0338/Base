package com.newzkl.platform.base.biz.store.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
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
     * BI 累计总销量, 不随上下架/取消选品回减
     */
    private Long totalSellNum;

    /**
     * 累计支付订单数
     */
    private Long totalPayOrderCount;

    /**
     * 累计营业额
     */
    private Money totalPayAmount;

    /**
     * 额外信息
     */
    private StoreExtInfo extInfo;
}