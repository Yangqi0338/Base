package com.newzkl.platform.base.biz.market.model.query.relation;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 查询市场商品请求对象
 *
 * @author niu
 * @description: 查询市场商品请求对象
 * @date
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MarketGoodsQuery extends PageQuery {

    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 市场id
     */
    private Long marketId;

    /**
     * 分类id
     */
    private Long categoryId;

    /**
     * 销售价左
     */
    private Money salePriceL;

    /**
     * 销售价右
     */
    private Money salePriceR;

    /**
     * SPU id 列表
     */
    private List<Long> goodIds;

    /**
     * 平台审核状态（非专属市场选品时只允许通过 P 侧审核的商品）
     */
    private CommonEnum.YesOrNo platformAuditFlag;

}
