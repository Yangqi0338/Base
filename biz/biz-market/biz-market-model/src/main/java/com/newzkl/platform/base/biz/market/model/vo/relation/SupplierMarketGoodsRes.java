package com.newzkl.platform.base.biz.market.model.vo.relation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import lombok.Getter;
import lombok.Setter;

/**
 * 供应商绑定市场的商品
 */
@Getter
@Setter
public class SupplierMarketGoodsRes extends GoodsRelationListVO {

    /**
     * 发货时效类型
     */
    private SpuEnum.DeliverTimeType deliverTimeType;
    /**
     * 运费模板
     */
    private FreightTemplateInfo freightTemplate;
    /**
     * 运费模板 ID
     */
    @JsonIgnore
    private Long freightTemplateId;
}
