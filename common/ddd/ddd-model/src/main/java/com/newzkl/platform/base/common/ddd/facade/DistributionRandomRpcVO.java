package com.newzkl.platform.base.common.ddd.facade;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店随机铺货商品 RPC 出参
 *
 * <p>只保留个人主页商品卡渲染所需字段</p>
 *
 * @author KC
 */
@Data
public class DistributionRandomRpcVO implements Serializable {

    /**
     * 铺货ID
     */
    private Long id;

    /**
     * 商品ID
     * @ext 关联 SPU
     */
    private Long goodsId;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品图片
     */
    private String img;

    /**
     * 销售价
     * @ext 渠道商铺货价, 单位分
     */
    private Integer sellPrice;
}