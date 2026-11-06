package com.newzkl.platform.base.biz.market.model.req.market;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * 查询绑定市场请求对象
 *
 * @author niu
 * @description: 查询绑定市场请求对象
 * @date
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class BindMarketListReq extends QuerySupport {

    /**
     * 客户id
     */
    private Long bindAccountId;

    /**
     * 市场名称
     */
    private String marketName;


    /**
     * 分类id
     */
    private Long categoryId;

    /**
     * 绑定市场排序方案
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序, 按市场创建时间倒序
         */
        DEFAULT(-1, "create_time", "DESC"),
        /**
         * 市场创建时间
         */
        CREATE_TIME(1, "create_time", null),
        /**
         * 市场商品数量
         */
        GOODS_NUM(2, "goods_num", null);

        /**
         * 排序编码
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
