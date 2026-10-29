package com.newzkl.platform.base.biz.content.model.banner.query;

import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 轮播图分页查询入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class BannerPageQuery extends PageQuery implements Serializable {

    /**
     * 业务类型
     */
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
