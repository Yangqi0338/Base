package com.newzkl.platform.base.biz.order.model.pallet;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 运费模板查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class FreightTemplateQuery extends BizPageQuery {
    /**
     * 名称
     */
    private String name;
    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "create_time", "DESC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}