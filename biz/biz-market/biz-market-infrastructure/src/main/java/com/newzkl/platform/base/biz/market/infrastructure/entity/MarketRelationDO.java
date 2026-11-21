package com.newzkl.platform.base.biz.market.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseCreatorDO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 市场关系 (整合 market_goods_relation + market_bind)
 *
 * <p>relationType=MARKET_GOODS: targetId=spu.id; relationType=MARKET_CHANNEL:
 * targetId=渠道商账户id (整合自 market_bind, bindType 业务上仅 CHANNEL)；
 * relationType=MARKET_SUPPLIER: targetId=供应商账户id。
 * 绑定人名称/商品编码等附属信息存 expand JSON</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class MarketRelationDO extends BaseCreatorDO {
    /**
     * 目标id (MARKET_GOODS=spu.id, MARKET_CHANNEL=渠道商账户id, MARKET_SUPPLIER=供应商账户id)
     */
    @Index
    private Long targetId;
    /**
     * 市场id
     */
    @Index
    private Long marketId;
    /**
     * 关系类型
     */
    private GoodsRelationEnum.GoodsRelation relationType;
    /**
     * 扩展信息
     */
    @JsonSerializable
    private MarketRelationExpand expand;
}
