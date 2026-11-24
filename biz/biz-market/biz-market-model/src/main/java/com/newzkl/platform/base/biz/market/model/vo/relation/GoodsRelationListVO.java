package com.newzkl.platform.base.biz.market.model.vo.relation;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import java.util.List;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品关系列表查询
 *
 * @author niu
 * @description: 商品关系列表查询
 * @date
 */
@Data
public class GoodsRelationListVO extends BaseRes {
    /**
     * 当前访问者有权查看的商品标签
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<DisplayTagVO> tags = List.of();

    /**
     * 商品id (存证业务编号, 商品审核通过存证以 spuId 取号)
     */
    @ChainBizNoField(bizType = BlockchainEnum.BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
    private Long goodsId;

    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 商品图片
     */
    private String goodsPicture;

    /**
     * 售价区间
     */
    private String sellPrice;

    /**
     * 销售价
     */
    private Money salePrice;


    /**
     * 销售价起始
     */
    private Money salePriceBegan;

    /**
     * 销售价结束
     */
    private Money salePriceEnd;

    /**
     * 销量
     */
    private Integer sellNum;

    /**
     * 时间
     */
    private LocalDateTime time;

    /**
     * 商品状态 2:上架中 3:待上架
     */
    private SpuEnum.State state;

    /**
     * 选品量
     */
    private Integer selectionNum;

    /**
     * 市场id
     */
    private Long marketId;

    /**
     * 市场名称
     */
    private String marketName;

    /**
     * 市场价
     */
    private Money marketPrice;
    /**
     * 最大利润
     */
    private Integer maxProfit;

    /**
     * 冗余: 供货价起始
     */
    private Money supplierPriceBegan;

    /**
     * 冗余: 供货价结束
     */
    private Money supplierPriceEnd;

    /**
     * 零售价
     */
    private Money unitPrice;
    /**
     * 扩展信息
     */
    private String expand;

    /** 是否选中 */
    private Boolean choose= false;
}
