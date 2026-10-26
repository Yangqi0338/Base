package com.newzkl.platform.base.biz.market.model.req.relation;

import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import lombok.Data;

import java.util.List;

/**
 * 保存商品关系请求对象
 *
 * @author niu
 * @description: 保存商品关系请求对象
 * @date
 */
@Data
public class SaveGoodsRelationReq {

    /**
     * 商品id集合
     */
    private List<Long> goodsIds;

    /**
     * 市场id
     */
    private Long marketId;

    /**
     * 关联关系
     */
    private GoodsRelationEnum.GoodsRelation relationType;

    /**
     * 扩展信息 (label 等)
     */
    private MarketRelationExpand expand;
}
