package com.newzkl.platform.base.biz.course.model.category.query;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 课程分类分页查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CourseCategoryQuery extends BizPageQuery {

    /**
     * 分类名称, 模糊查询
     */
    private String categoryName;

    /**
     * 分类名称, 精确查询
     *
     * <p>供唯一性校验使用, 与模糊查询字段 {@link #categoryName} 互斥; 为空不参与查询。</p>
     */
    private String categoryNameEq;

    /**
     * 排除的分类主键
     *
     * <p>唯一性校验时排除自身, 为空不排除。</p>
     */
    private Long notId;

    /**
     * 是否启用
     *
     * @ext 1-启用, 0-禁用; 为空查全部
     */
    private Integer isEnabled;

    /**
     * 身份口径
     *
     * @ext 为空按 CHANNEL, PLATFORM 为学习中心分类
     */
    private AccountEnum.Identity identity;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "sort,id", "ASC,DESC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
