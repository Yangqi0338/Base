package com.newzkl.platform.base.biz.content.model.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.RecommendGroupEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.io.Serializable;
import java.util.List;

/**
 * 视频分类分页查询入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class VideoCategoryQuery extends BizPageQuery implements Serializable {

    /**
     * 分类名称(模糊匹配)
     */
    private String name;

    /**
     * 推荐人群名称集合
     */
    private List<RecommendGroupEnum> recommendGroups;

    /**
     * 是否启用(0-禁用, 1-启用)
     */
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 视频分类排序方案
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认
         */
        DEFAULT(-1, "sort,id", "ASC,DESC"),
        ;

        /**
         * 排序编码
         */
        private final Integer code;

        /**
         * 排序字段, 多字段逗号分隔
         */
        private final String field;

        /**
         * 排序方向, 多字段逗号分隔
         */
        private final String mode;
    }
}

