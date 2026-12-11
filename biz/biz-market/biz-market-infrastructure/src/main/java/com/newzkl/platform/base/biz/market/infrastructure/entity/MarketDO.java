package com.newzkl.platform.base.biz.market.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;

/**
 * @author 
 * 市场
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class MarketDO extends BaseDO {
    /**
     * 市场名称
     */
    protected String marketName;
    /**
     * 市场logo
     */
    protected String marketLogo;
    /**
     * 市场简介
     */
    protected String marketDesc;
    /**
     * 分类id
     */
    @Index
    protected Long categoryId;
    /**
     * 商品数量
     */
    protected Integer goodsNum;
    /**
     * 渠道商绑定数
     */
    protected Integer subBindNum;
    /**
     * 商品总销量
     */
    protected Integer sellNum;
    /**
     * 总销售额
     */
    protected Money sellAmount;
    /**
     * 市场类型
     */
    protected MarketEnum.MarketTypeEnum marketType;
}