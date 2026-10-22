package com.newzkl.platform.base.biz.user.model.relation.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 用户关注列表分页查询请求
 *
 * <p>TODO[future-common] study 子域迁移后，评估是否统一至共享内核。</p>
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
     * 被关注者ID
     * @ext 为空时不追加
     */
    private Long followingId;

    /**
     * 被关注者ID集合
     * @ext 为空时不追加
     */
    private List<Long> followingIds;

    /**
     * 是否按主键倒序
     * @ext true 时追加 id DESC
     */
    private Boolean orderByIdDesc;
}
