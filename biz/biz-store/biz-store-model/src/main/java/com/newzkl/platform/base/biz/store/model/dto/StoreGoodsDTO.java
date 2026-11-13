package com.newzkl.platform.base.biz.store.model.dto;

import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsInfo;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author
 * 铺货列表
 */
@Data
public class StoreGoodsDTO extends BaseDTO {
    /**
     * 铺货表SPU ID
     */
    private Long goodsId;
    /**
     * 商品ID
     */
    private Long spuId;
    /**
     * 商品编码 (冗余自 spu.code, 出参直读)
     */
    private String spuCode;
    /**
     * skuId
     */
    private Long skuId;
    /**
     * 市场id
     */
    private Long marketId;
    /**
     * 选品来源
     */
    private StoreGoodsEnum.Source source;
    /**
     * 数据类型 0：商品  1：sku
     */
    private StoreGoodsEnum.Type dataType;
    /**
     * 销售价
     */
    private Money sellPrice;
    /**
     * 销量
     */
    private Integer sellNum;

    /**
     * 虚拟销量
     */
    private Integer virtualSaleNum;

    /**
     * 门店id
     */
    private Long storeId;

    /**
     * 商品状态 0:上架  1：下架
     */
    private StoreGoodsEnum.State state;
    /**
     * 下架子状态
     */
    private StoreGoodsEnum.SubState subState;
    /**
     * 渠道商id
     */
    private Long channelId;

    /**
     * 选品名称
     */
    private String name;
    /**
     * SPU 分类 ID
     */
    private Long spuCategoryId;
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
    private StoreGoodsInfo goodsInfo;
    /**
     * 上架时间
     */
    private LocalDateTime upTime;

    /**
     * 营销视频ID
     */
    private Long videoId;
}
