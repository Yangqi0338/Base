package com.newzkl.platform.base.biz.store.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreAccountDO;
import com.newzkl.platform.base.biz.store.model.query.StoreAccountQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

@Mapper
@Repository
public interface StoreAccountDAO extends BaseMapper<StoreAccountDO> {

    /**
     * 构建门店客户通用查询条件
     *
     * @param req 查询参数
     * @return 查询条件，恒非 null
     */
    default BaseLambdaQueryWrapper<StoreAccountDO> getLw(StoreAccountQuery req) {
        BaseLambdaQueryWrapper<StoreAccountDO> wrapper = new BaseLambdaQueryWrapper<>(StoreAccountDO.class);
        wrapper.notEmptyEq(StoreAccountDO::getAccountId, req.getAccountId())
                .notEmptyEq(StoreAccountDO::getChannelId, req.getChannelId())
                .notEmptyIn(StoreAccountDO::getAccountId, req.getAccountIdList())
                .notEmptyEq(StoreAccountDO::getStoreId, req.getStoreId())
                .notEmptyIn(StoreAccountDO::getStoreId, req.getStoreIdList())
                .notEmptyEq(StoreAccountDO::getIsDefault, req.getIsDefault())
                .notEmptyEq(StoreAccountDO::getRelationType, req.getRelationType())
                .doBetween(StoreAccountDO::getCreateTime, req.getBandTimeL(), req.getBandTimeR())
                .doBetween(StoreAccountDO::getLastViewTime, req.getViewTimeL(), req.getViewTimeR());
        wrapper.orderBy(req);
        return wrapper;
    }
}
