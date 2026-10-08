package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * AI 媒体价格配置
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_media_price")
@TableIndexes(@TableIndex(name = "price_code", type = IndexTypeEnum.UNIQUE, fields = {"priceCode"}))
public class AiMediaPriceDO extends BaseDO {

    /**
     * 价格档位编码
     */
    @ColumnNotNull(true)
    @ColumnType(length = 32)
    private String priceCode;

    /**
     * 模型成本
     * @ext 落库单位分
     */
    @ColumnNotNull(true)
    private Money modelCost;

    /**
     * 平台售价
     * @ext 落库单位分
     */
    @ColumnNotNull(true)
    private Money unitPrice;
}
