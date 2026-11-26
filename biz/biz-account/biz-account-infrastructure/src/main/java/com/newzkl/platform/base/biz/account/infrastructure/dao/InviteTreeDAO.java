package com.newzkl.platform.base.biz.account.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.account.infrastructure.entity.InviteTreeDO;
import com.newzkl.platform.base.biz.account.model.invitetree.req.InviteTreeQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 邀请树DAO
 *
 * @author noah
 */
@Mapper
public interface InviteTreeDAO extends BaseMapper<InviteTreeDO> {

    /**
     * 邀请树通用条件组装
     *
     * @param query 查询条件, 各条件可空, 空条件不参与过滤
     * @return 条件包装器
     */
    default BaseLambdaQueryWrapper<InviteTreeDO> getLw(InviteTreeQuery query) {
        return new BaseLambdaQueryWrapper<InviteTreeDO>()
                .notEmptyEq(InviteTreeDO::getAncestorId, query.getAncestorId())
                .notEmptyEq(InviteTreeDO::getDescendantId, query.getDescendantId())
                .notEmptyIn(InviteTreeDO::getDescendantId, query.getDescendantIdList())
                .notEmptyGe(InviteTreeDO::getDepth, query.getMinDepth())
                .notEmptyLe(InviteTreeDO::getDepth, query.getMaxDepth())
                .notEmptyEq(InviteTreeDO::getEnable, query.getEnable())
                ;
    }
}
