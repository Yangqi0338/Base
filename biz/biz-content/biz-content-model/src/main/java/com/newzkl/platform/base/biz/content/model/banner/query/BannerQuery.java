package com.newzkl.platform.base.biz.content.model.banner.query;

import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.io.Serializable;

/**
 * 轮播图查询入参
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BannerQuery extends PageQuery implements Serializable {

    /**
     * 业务类型
     */
    @NotNull
    private BannerBizType bizType;

    /**
     * 是否启用
     */
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "sort,id", "ASC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
