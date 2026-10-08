package com.newzkl.platform.base.biz.store.model.dto.distribution;

import com.newzkl.platform.base.biz.store.model.vo.distribution.StoreGoodsInfoVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author
 * 铺货列表
 */
@Data
public class StoreGoodsDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    /**
     * 铺货表SPU ID
     */
    private Long goodsId;
    /**
     * spu.id (原 goodsId 语义)
     */
    private Long spuId;
    /**
     * skuId
     */
    private Long skuId;
    /**
     * 来源
     * @see StoreGoodsEnum.Source
     */
    private Long marketId;
    /**
     * 数据类型 0：商品  1：sku
     */
    private StoreGoodsEnum.Type dataType;
    /**
     * 销售价 (Money, 落库 BIGINT 分)
     */
    private Money sellPrice;
    /**
     * 销量
     */
    private Integer sellNum;
    /** 虚拟销量快照 */
    private Integer virtualSaleNum;
    /**
     * 门店id
     */
    private Long storeId;
    /**
     * 商品状态 0:下架  1：上架  -1：回收站
     */
    private StoreGoodsEnum.State goodsState;
    /**
     * 渠道商id
     */
    private Long channelId;
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    /**
     * 建议零售价
     */
    private Money unitPrice;
    /**
     * 供货价
     */
    private Money supplierPrice;
    /**
     * 商品信息
     */
    private StoreGoodsInfoVO goodsInfo;
    /**
     * 是否需要更新：0不需要，1需要
     */
    private Integer needUpdate;
    /**
     * 上架时间
     */
    private LocalDateTime upTime;
}
