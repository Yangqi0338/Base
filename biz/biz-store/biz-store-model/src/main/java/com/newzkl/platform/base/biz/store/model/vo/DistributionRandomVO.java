package com.newzkl.platform.base.biz.store.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

/**
 * 铺货VO
 */
@Data
public class DistributionRandomVO {
    /** 主键ID */
    private Long id;

    /**
     * skuId
     */
    private Long skuId;

    /**
     * 商品id
     */
    private Long goodsId;

    /**
     * 商品ID
     *
     * @ext 仅用于商品审核存证取号，不参与 JSON 序列化
     */
    @JsonIgnore
    @ChainBizNoField(bizType = BlockchainEnum.BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
    private Long spuId;

    /**
     * 商品编码 (spu.code)
     */
    private String spuCode;

    /**
     * 销售价
     */
    private Money sellPrice;

    /**
     * 销量
     */
    private Integer sellNum;

    /**
     * 门店id
     */
    private Long storeId;

    /**
     * 门店名称
     */
    private String storeName;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品图片
     */
    private String img;

}
