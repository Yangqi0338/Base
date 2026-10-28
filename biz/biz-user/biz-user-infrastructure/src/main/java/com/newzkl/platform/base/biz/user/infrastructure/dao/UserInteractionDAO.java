package com.newzkl.platform.base.biz.user.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.user.infrastructure.entity.UserInteractionDO;
import com.newzkl.platform.base.biz.user.model.interaction.query.InteractionQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;


/**
 * 用户互动操作 Mapper
 *
 * @author sijiwang
 */
@Mapper
public interface UserInteractionDAO extends BaseMapper<UserInteractionDO> {

    default BaseLambdaQueryWrapper<UserInteractionDO> getLw(InteractionQuery query) {
        BaseLambdaQueryWrapper<UserInteractionDO> queryWrapper = new BaseLambdaQueryWrapper<UserInteractionDO>()
                .notEmptyIn(UserInteractionDO::getUserId, query.getUserIdList())
                .notEmptyEq(UserInteractionDO::getTargetType, query.getTargetType())
                .notEmptyEq(UserInteractionDO::getActionType, query.getActionType())
                .notEmptyEq(UserInteractionDO::getStoreId, query.getStoreId())
                .notEmptyEq(UserInteractionDO::getTargetId, query.getTargetId())
                ;
        queryWrapper.orderByDesc(UserInteractionDO::getId);
        return queryWrapper;
    }

    /**
     * 按目标类型与目标ID分组统计互动数
     *
     * <p>只统计未删除记录, 结果按目标与操作类型各一行。</p>
     *
     * @param targetTypeList 目标类型编码列表, 调用方保证非空
     * @param targetIdList   目标ID列表, 调用方保证非空
     * @return 分组统计结果
     */
}
