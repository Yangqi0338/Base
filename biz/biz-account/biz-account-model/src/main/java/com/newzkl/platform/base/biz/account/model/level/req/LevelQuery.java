package com.newzkl.platform.base.biz.account.model.level.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;

/**
 * 等级模板查询入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LevelQuery extends BizPageQuery {

    /**
     * 端
     */
    private AccountEnum.Client type;

    /**
     * 权益场景
     */
    private PrivilegeEnum.PlanType planType;

    /**
     * 级别
     */
    private Integer value;

    /**
     * 是否开启: 是 / 否, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo enable;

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
