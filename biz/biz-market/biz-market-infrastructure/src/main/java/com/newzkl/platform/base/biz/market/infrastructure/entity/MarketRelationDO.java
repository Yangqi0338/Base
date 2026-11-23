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
 * 市场关联对象
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class MarketRelationDO extends BaseCreatorDO {
    /**
     * 关联对象 ID
     *
     * @ext 随关系类型表示商品、渠道商、供应商或商品分类 ID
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
