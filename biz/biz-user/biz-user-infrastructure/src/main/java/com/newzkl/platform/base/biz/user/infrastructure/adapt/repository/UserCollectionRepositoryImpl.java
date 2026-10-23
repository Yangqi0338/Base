package com.newzkl.platform.base.biz.user.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.user.domain.adapt.repository.UserCollectionRepository;
import com.newzkl.platform.base.biz.user.infrastructure.dao.UserCollectionDAO;
import com.newzkl.platform.base.biz.user.infrastructure.entity.UserCollectionDO;
import com.newzkl.platform.base.biz.user.model.relation.query.UserCollectionQuery;
import com.newzkl.platform.base.biz.user.model.relation.dto.UserCollectionDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 用户收藏仓储实现
 *
 * @author sijiwang
 */
@Repository
@RequiredArgsConstructor
public class UserCollectionRepositoryImpl extends RepositorySupport implements UserCollectionRepository {

    @Resource
    private UserCollectionDAO userCollectionMapper;

    @Override
    public UserCollectionDTO save(UserCollectionDTO userCollection) {
        UserCollectionDO doObj = TransferUtils.transfer(userCollection, UserCollectionDO.class);
        if (doObj.getId() == null) {
            userCollectionMapper.insert(doObj);
        } else {
            userCollectionMapper.updateById(doObj);
        }
        return TransferUtils.transfer(doObj, UserCollectionDTO.class);
    }

    @Override
    public Boolean validByDistributionId(Long distributionId, Integer isValid) {
        CommonEnum.YesOrNo validValue = CommonEnum.YesOrNo.reverse(isValid);
        UserCollectionQuery query = new UserCollectionQuery();
        query.setStoreGoodsId(distributionId);
        query.setIsValid(validValue);
        BaseLambdaQueryWrapper<UserCollectionDO> lw = userCollectionMapper.getLw(query);
        BaseLambdaUpdateWrapper<UserCollectionDO> updateWrapper = lw.toUpdate();
        updateWrapper.set(UserCollectionDO::getIsValid, CommonEnum.YesOrNo.getByCode(isValid));
        int update = userCollectionMapper.update(null, updateWrapper);
        return update > 0;
    }

    @Override
    public List<UserCollectionDTO> findByUserId(Long userId) {
        UserCollectionQuery query = new UserCollectionQuery();
        query.setUserId(userId);
        List<UserCollectionDO> doList = userCollectionMapper.selectList(userCollectionMapper.getLw(query));
        return TransferUtils.transfers(doList, UserCollectionDTO.class);
    }

    @Override
    public Optional<UserCollectionDTO> findWithDeletedByUserIdAndProductId(Long userId, Long storeGoodsId) {
        UserCollectionDO doObj = userCollectionMapper.selectWithDeletedByUserId(userId, storeGoodsId);
        return Optional.ofNullable(TransferUtils.transfer(doObj, UserCollectionDTO.class));
    }

    @Override
    public boolean logicDeleteByUserIdAndProductId(Long id) {
        // 物理删除, 对齐旧语义; 逻辑删会让 checkIsCollected(含已删口径) 取消后仍判已收藏
        return userCollectionMapper.deleteById(id) > 0;
    }

    @Override
    public Page<UserCollectionDTO> findPageByUserId(UserCollectionQuery query) {
        Page<UserCollectionDO> doPage = userCollectionMapper.selectPage(
                RepositorySupport.page(query), userCollectionMapper.getLw(query));
        return TransferUtils.transferPage(doPage, (doObj)-> TransferUtils.transfer(doObj, UserCollectionDTO.class));
    }

    @Override
    public Boolean uncollectedInvalidProduct(Long accountId) {
        UserCollectionQuery query = new UserCollectionQuery();
        query.setUserId(accountId);
        query.setIsValid(CommonEnum.YesOrNo.YES);
        BaseLambdaQueryWrapper<UserCollectionDO> lw = userCollectionMapper.getLw(query);
        BaseLambdaUpdateWrapper<UserCollectionDO> updateWrapper = lw.toUpdate();
        updateWrapper.set(UserCollectionDO::getIsValid, CommonEnum.YesOrNo.NO);
        int effectRows = userCollectionMapper.update(null, updateWrapper);
        return effectRows > 0;
    }

    @Override
    public Boolean validByDistributionIds(List<Long> storeGoodsIds, CommonEnum.YesOrNo isValid) {
        if (CollUtil.isEmpty(storeGoodsIds) || isValid == null) {
            return false;
        }
        // 上下架联动按铺货ID批量置收藏有效性: 一次条件更新 store_goods_id IN (...),
        // 不按用户过滤(同一铺货的所有收藏人同步失效/恢复)
        BaseLambdaQueryWrapper<UserCollectionDO> lw = new BaseLambdaQueryWrapper<>(UserCollectionDO.class);
        lw.notEmptyIn(UserCollectionDO::getStoreGoodsId, storeGoodsIds);
        BaseLambdaUpdateWrapper<UserCollectionDO> updateWrapper = lw.toUpdate();
        updateWrapper.set(UserCollectionDO::getIsValid, isValid);
        return userCollectionMapper.update(null, updateWrapper) > 0;
    }
}
