package com.newzkl.platform.base.biz.account.model.level.req;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 等级查询入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LevelQuery extends BizPageQuery {

    /**
     * 身份
     */
    private AccountEnum.Identity type;

    /**
     * 等级值
     */
    private Integer value;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "value", "ASC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
