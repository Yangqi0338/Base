package com.newzkl.platform.base.biz.market.model.vo.relation;

import lombok.Data;

/**
 * 市场关系扩展信息
 *
 * <p>由 MarketGoodsInfoVO 改名而来: goodsCode 对应 spu.code; userName 收编原
 * market_bind.user_name (bind 整合进 relation 后随 expand 走)</p>
 *
 * @author KC
 */
@Data
public class MarketRelationExpand {

    /**
     * 赠送LT积分
     */
    private Integer giftLTPoints;

    /**
     * 商品标签
     */
    private String label;

    /**
     * 任务红包比例
     */
    private Integer taskRedPacketRatio;

    /**
     * 商品编码 (spu.code)
     */
    private String goodsCode;

    /**
     * 商品名称
     */
     private String goodsName;

    /**
     * 客户名称 (整合自 market_bind.user_name)
     */
    private String userName;
}
