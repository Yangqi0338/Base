package com.newzkl.platform.base.biz.course.model.follow.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 用户关注讲师列表分页查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class UserFollowQuery extends BizPageQuery {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 讲师ID, 精确查询
     *
     * <p>按用户与讲师取关注记录时使用; 为空不参与查询。</p>
     */
    private Long lecturerId;

    /**
     * 讲师/渠道商名称, 模糊查询
     */
    private String lecturerName;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "follow_time", "DESC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
