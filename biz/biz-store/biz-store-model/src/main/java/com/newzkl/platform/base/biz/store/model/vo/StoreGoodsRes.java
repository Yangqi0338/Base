package com.newzkl.platform.base.biz.store.model.vo;

import cn.hutool.core.lang.Opt;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author niu
 * @description: 铺货商品列表返回对象
 * @date 2024/4/2 16:33
 */
@Data
public class StoreGoodsRes extends BaseRes {
    /**
     * 当前访问者有权查看的商品标签
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<DisplayTagVO> tags = List.of();

    /**
     * 商品id
     */
    private Long goodsId;

    /**
     * 商品ID (存证业务编号, 商品审核通过存证以 spuId 取号)
     */
    @ChainBizNoField(bizType = BlockchainEnum.BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
    private Long spuId;

    /**
     * 商品编码 (spu.code)
     */
    private String spuCode;

    /**
     * skuId
     */
    private Long skuId;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 市场id
     */
    private Long marketId;

    /**
     * 选品来源
     */
    private StoreGoodsEnum.Source source;

    /**
     * 售价
     *
     * <p>与详情出参 {@code DistributionGoodsDetailRes#sellPrice} 同口径, 持 {@link Money} 值对象:
     * 出参由 Jackson 序列化为元字符串(如 {@code "39.90"}), 避免 Integer 截断丢角分;
     * 前端 {@code parseDistributionRow} 的 {@code toYuan} 已兼容元字符串/数字/Money 对象三种形态</p>
     */
    private Money sellPrice;

    /**
     * 市场价
     */
    private Integer marketPrice;

    /**
     * 销量 (店铺行真实销量)
     */
    private Integer sellNum;

    /**
     * 状态
     */
    private StoreGoodsEnum.State state;

    /**
     * 下架子状态
     */
    private StoreGoodsEnum.SubState subState;

    /**
     * 是否允许渠道商上架
     *
     * @return 无子状态或子状态允许上架时返回 true
     */
    public Boolean getCanList() {
        return subState == null || subState.isCanList();
    }

    /**
     * 平台商品状态
     */
    private SpuEnum.State spuState;

    /**
     * 商品信息
     */
    @JsonUnwrapped
    private StoreGoodsInfo goodsInfo;

    /**
     * 零售价
     */
    private Money unitPrice;

    /**
     * 供货价
     */
    private Money supplierPrice;

    /**
     * 上架时间
     */
    private LocalDateTime upTime;

    /**
     * SKU ID集合
     */
    private List<Long> skuIds;

    /**
     * 门店名称
     */
    private String storeName;

    /**
     * 门店Id
     */
    private Long storeId;

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 渠道商名称
     */
    @JsonUnwrapped(prefix = "channel")
    private AccountInfo channel;

    public String getChannelName(){
        return Opt.ofNullable(channel).map(AccountInfo::getNickname).orElse(null);
    }

    /**
     * 供应商ID
     *
     * <p>取 SPU 归属供应商账号 (spu.accountId)</p>
     */
    private Long supplierId;

    /**
     * 供应商展示信息 (名称/头像)
     */
    @JsonUnwrapped(prefix = "supplier")
    private AccountInfo supplier;

    public String getSupplierName(){
        return Opt.ofNullable(supplier).map(AccountInfo::getNickname).orElse(null);
    }

    /**
     * 品牌ID
     */
    private Long brandId;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 分类名称
     */
    private String categoryName;

    /**
     * 平台商品预计库存（SPU 下所有 SKU 库存总和；会订货等第三方货盘为 null）
     */
    private Integer stock;

    public Money getMinProfit(){
        if (sellPrice == null || supplierPrice == null) return Money.ZERO;
        return this.getSellPrice().subtract(this.getSupplierPrice());
    }
}
