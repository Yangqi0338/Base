package com.newzkl.platform.base.biz.market.model.dto.relation;

import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import lombok.Data;

/**
 * 市场关系 (市场-商品 / 市场-渠道 / 市场-供应商)
 */
@Data
public class MarketGoodsRelationDTO extends BaseDTO {

    /**
     * 商品id
     */
    private Long goodsId;
    /**
     * 市场id
     */
    private Long marketId;
    /**
     * 关系类型
     */
    private GoodsRelationEnum.GoodsRelation relationType;
    /**
     * 扩展信息 (userName / goodsCode / label 等)
     */
    private MarketRelationExpand expand;

}
