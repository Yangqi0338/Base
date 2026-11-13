package com.newzkl.platform.base.biz.store.model.vo;

import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.Data;

/**
 * StoreGoods 中的商品名称与图片
 */
@Data
public class StoreGoodsInfo {

    /**
     * 商品名称
     */
    private String spuName;

    /**
     * 商品图片
     */
    private String spuImg;

    /**
     * 商品标题
     */
    private String title;

    /**
     * 发货时效类型
     */
    private SpuEnum.DeliverTimeType deliverTimeType;

    /**
     * 最大发货天数快照
     */
    private Integer maxDeliverDay;

    /**
     * 素材ID
     */
    private Long materialId;

}
