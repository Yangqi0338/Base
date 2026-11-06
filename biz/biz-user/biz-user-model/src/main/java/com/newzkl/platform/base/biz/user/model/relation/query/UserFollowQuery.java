package com.newzkl.platform.base.biz.user.model.relation.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;

/**
 * 用户关注列表分页查询请求
 *
 * @author sijiwang
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class UserFollowQuery extends BizPageQuery {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 讲师/渠道商名称
     * @ext 模糊查询
     */
    private String lecturerName;

    /**
     * 讲师分类ID
     */
    private Long categoryId;

    /**
     * 关注者ID
     * @ext 为空时不追加
     */
    private Long followerId;

    /**
     * 被关注者ID集合
     * @ext 为空时不追加
     */
    private List<Long> followingIds;
    public void setFollowingId(Long followingId) {
        this.followingIds = doWrapperList(this.followingIds, followingId);
    }

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 排序项
         */
        DEFAULT(-1, "id", "DESC"),
        ;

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
