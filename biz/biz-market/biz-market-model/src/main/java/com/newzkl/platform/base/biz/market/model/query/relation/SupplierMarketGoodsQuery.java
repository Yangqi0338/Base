package com.newzkl.platform.base.biz.market.model.query.relation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 供应商绑定市场商品分页条件
 *
 * <p>sortField 接受 sellNum、supplierPrice、1 或 2，按数组顺序应用排序</p>
 * <p>sortMode 与 sortField 按下标对应，接受 ASC 或 DESC，默认按销量降序</p>
 */
@Getter
@Setter
public class SupplierMarketGoodsQuery extends BizPageQuery {

    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 最低供货价
     */
    private Money[] supplyPrice;

    /**
     * 平台商品分类 ID
     */
    private Long categoryId;

    /**
     * 供应商市场商品排序项
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /** 默认按销量降序 */
        DEFAULT(-1, "sp.id", "DESC"),
        /** 销量 */
        SELL_NUM(1, "sp.sell_num", "DESC"),
        /** 供货价 */
        SUPPLIER_PRICE(2, "sp.supply_price", "DESC");

        /**
         * 排序项编码
         */
        private final Integer code;

        /**
         * 排序字段
         */
        private final String field;

        /**
         * 排序方向
         */
        private final String mode;
    }
}
