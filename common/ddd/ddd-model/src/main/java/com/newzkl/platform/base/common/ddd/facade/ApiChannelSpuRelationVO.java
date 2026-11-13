package com.newzkl.platform.base.common.ddd.facade;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import java.util.List;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * @author muc_fang
 * @Description: 渠道商商品关系信息
 * @date 2024/1/216:06
 */
@Data
public class ApiChannelSpuRelationVO extends BaseRes {
    /**
     * 标签查询使用的平台原始商品主键
     * <p>内部组装信息，不改变既有对外选品主键</p>
     */
    @JsonIgnore
    private Long platformSpuId;
    /**
     * 当前访问者有权查看的商品标签
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<DisplayTagVO> tags = List.of();
    private static final long serialVersionUID = 1L;
    /**
     * spu_Id
     */
    @NotNull
    private Long spuId;
    /**
     * 名称
     */
    @NotNull
    private String name;
    /**
     * 图片
     */
    @NotNull
    private String img;
    /**
     * 商品上下架状态
     *
     * <p>仅 0 上架 / 1 下架</p>
     */
    @NotNull
    private StoreGoodsEnum.State spuState;
    /**
     * 销售价起始: 单位分
     */
    private Integer salePriceBegan;
    /**
     * 销售价结束
     */
    private Integer salePriceEnd;

    /**
     * 市场类型：GENERAL-普通市场，SPECIAL-专区市场
     */
    private MarketEnum.MarketTypeEnum marketType;

    /**
     * 冗余: 建议零售价(to c)
     */
    private Money unitPrice;

    /**
     * 最小计价数
     */
    private Double minPricingNum;

    /**
     * 扩展信息 (label / goodsCode 等, market_relation.expand JSON)
     */
    private String expand;

    /**
     * 金价更新时间
     */
    private String goldPriceUpdateTime;

}
