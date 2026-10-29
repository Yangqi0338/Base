package com.newzkl.platform.base.biz.user.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.user.infrastructure.entity.UserFollowDO;
import com.newzkl.platform.base.biz.user.model.relation.query.UserFollowQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户关注 Mapper
 *
 * <p>原 {@code getLwByFollowerId} / {@code getLwByFollowerIdOrderByIdDesc} / {@code getLwByFollowingId} /
 * {@code getLwByFollowingIdOrderByIdDesc} / {@code getLwByFollowerAndFollowing} /
 * {@code getLwByFollowerIdAndFollowingIds} 六个条件方法已收敛为单个 {@link #getLw(UserFollowQuery)}:
 * 关注者、被关注者、被关注者集合与倒序标记均由查询对象携带, 为空时不追加对应条件。</p>
 *
 * @author sijiwang
 */
@Mapper
public interface UserFollowDAO extends BaseMapper<UserFollowDO> {

    /**
     * 构建关注关系查询条件
     *
     * @param query 查询条件
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<UserFollowDO> getLw(UserFollowQuery query) {
        BaseLambdaQueryWrapper<UserFollowDO> lw = new BaseLambdaQueryWrapper<>(UserFollowDO.class);
        lw.notNullEq(UserFollowDO::getFollowerId, query.getFollowerId())
                .notNullEq(UserFollowDO::getFollowingId, query.getFollowingId())
                .notEmptyIn(UserFollowDO::getFollowingId, query.getFollowingIds());
        if (Boolean.TRUE.equals(query.getOrderByIdDesc())) {
            lw.orderByDesc(UserFollowDO::getId);
        }
        lw.orderBy(query);
        return lw;
    }
}
