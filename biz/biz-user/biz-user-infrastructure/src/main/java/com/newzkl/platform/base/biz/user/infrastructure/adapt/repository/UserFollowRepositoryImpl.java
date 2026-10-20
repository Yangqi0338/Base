package com.newzkl.platform.base.biz.user.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.user.domain.adapt.repository.UserFollowRepository;
import com.newzkl.platform.base.biz.user.infrastructure.dao.UserFollowDAO;
import com.newzkl.platform.base.biz.user.infrastructure.entity.UserFollowDO;
import com.newzkl.platform.base.biz.user.model.relation.query.UserFollowQuery;
import com.newzkl.platform.base.biz.user.model.relation.dto.UserFollowDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户关注仓储实现
 *
 * <p>迁移说明：findFollowingPage/findFollowerPage 保留 Page 分页壳直返，
 * 分页对象统一由 {@link RepositorySupport#page} 构造。</p>
 *
 * @author sijiwang
 */
@Repository
@RequiredArgsConstructor
public class UserFollowRepositoryImpl extends RepositorySupport implements UserFollowRepository {

    @Resource
    private UserFollowDAO userFollowDAO;

    /**
     * 数据对象转领域实体
     *
     * @param doObj 数据对象
     * @return 领域实体
     */
    private UserFollowDTO toDomain(UserFollowDO doObj) {
        if (doObj == null) {
            return null;
        }
        UserFollowDTO entity = new UserFollowDTO();
        entity.setId(doObj.getId());
        entity.setFollower(doObj.getFollowerId());
        entity.setFollowing(doObj.getFollowingId());
        entity.setCreateTime(doObj.getCreateTime());
        return entity;
    }

    /**
     * 领域实体转数据对象
     *
     * @param entity 领域实体
     * @return 数据对象
     */
    private UserFollowDO toDO(UserFollowDTO entity) {
        UserFollowDO doObj = new UserFollowDO();
        doObj.setId(entity.getId());
        doObj.setFollowerId(entity.getFollower());
        doObj.setFollowingId(entity.getFollowing());
        doObj.setCreateTime(entity.getCreateTime());
        return doObj;
    }

    @Override
    public UserFollowDTO save(UserFollowDTO userFollow) {
        UserFollowDO doObj = toDO(userFollow);
        if (doObj.getCreateTime() == null) {
            doObj.setCreateTime(LocalDateTime.now());
        }
        userFollowDAO.insert(doObj);
        return toDomain(doObj);
    }

    @Override
    public boolean delete(Long follower, Long following) {
        UserFollowQuery query = new UserFollowQuery();
        query.setFollowerId(follower);
        query.setFollowingId(following);
        return userFollowDAO.delete(userFollowDAO.getLw(query)) > 0;
    }

    @Override
    public boolean isFollowed(Long follower, Long following) {
        UserFollowQuery query = new UserFollowQuery();
        query.setFollowerId(follower);
        query.setFollowingId(following);
        Long count = userFollowDAO.selectCount(userFollowDAO.getLw(query));
        return count != null && count > 0;
    }

    @Override
    public List<UserFollowDTO> findFollowingList(Long follower) {
        UserFollowQuery query = new UserFollowQuery();
        query.setFollowerId(follower);
        query.setOrderByIdDesc(Boolean.TRUE);
        List<UserFollowDO> doList = userFollowDAO.selectList(userFollowDAO.getLw(query));
        return doList.stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public Page<UserFollowDTO> findFollowingPage(UserFollowQuery query) {
        query.setFollowerId(query.getUserId());
        query.setOrderByIdDesc(Boolean.TRUE);
        Page<UserFollowDO> doPage = userFollowDAO.selectPage(RepositorySupport.page(query),
                userFollowDAO.getLw(query));
        return TransferUtils.transferPage(doPage, this::toDomain);
    }

    @Override
    public List<UserFollowDTO> findFollowerList(Long following) {
        UserFollowQuery query = new UserFollowQuery();
        query.setFollowingId(following);
        query.setOrderByIdDesc(Boolean.TRUE);
        List<UserFollowDO> doList = userFollowDAO.selectList(userFollowDAO.getLw(query));
        return doList.stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public Page<UserFollowDTO> findFollowerPage(UserFollowQuery query) {
        query.setFollowingId(query.getUserId());
        query.setOrderByIdDesc(Boolean.TRUE);
        Page<UserFollowDO> doPage = userFollowDAO.selectPage(RepositorySupport.page(query),
                userFollowDAO.getLw(query));
        return TransferUtils.transferPage(doPage, this::toDomain);
    }

    @Override
    public int countFollowing(Long follower) {
        UserFollowQuery query = new UserFollowQuery();
        query.setFollowerId(follower);
        Long count = userFollowDAO.selectCount(userFollowDAO.getLw(query));
        return count != null ? count.intValue() : 0;
    }

    @Override
    public int countFollower(Long following) {
        UserFollowQuery query = new UserFollowQuery();
        query.setFollowingId(following);
        Long count = userFollowDAO.selectCount(userFollowDAO.getLw(query));
        return count != null ? count.intValue() : 0;
    }

    @Override
    public Set<Long> batchIsFollowed(Long followerId, List<Long> followingIds) {
        if (followerId == null || followingIds == null || followingIds.isEmpty()) {
            return new HashSet<>();
        }
        UserFollowQuery query = new UserFollowQuery();
        query.setFollowerId(followerId);
        query.setFollowingIds(followingIds);
        List<UserFollowDO> followList = userFollowDAO.selectList(userFollowDAO.getLw(query));
        return followList.stream()
                .map(UserFollowDO::getFollowingId)
                .collect(Collectors.toSet());
    }
}
