package com.newzkl.platform.base.biz.store.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreZoneDO;
import com.newzkl.platform.base.biz.store.model.query.StoreZoneQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreZoneEnum;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 门店专区表DAO接口
 *
 * @author KC
 */
@Mapper
public interface StoreZoneDAO extends BaseMapper<StoreZoneDO> {

    /**
     * 构建门店专区通用查询条件
     *
     * @param query 查询参数
     * @return 查询条件，恒非 null
     */
    default BaseLambdaQueryWrapper<StoreZoneDO> getLw(StoreZoneQuery query) {
        BaseLambdaQueryWrapper<StoreZoneDO> wrapper = new BaseLambdaQueryWrapper<>(StoreZoneDO.class);
        if (query == null) {
            wrapper.orderByDesc(StoreZoneDO::getId);
            return wrapper;
        }
        wrapper.notEmptyEq(StoreZoneDO::getDataType, query.getDataType())
                .notEmptyEq(StoreZoneDO::getPid, query.getPid())
                .notEmptyIn(StoreZoneDO::getPid, query.getPidList())
                .notEmptyEq(StoreZoneDO::getZoneCode, query.getZoneCode())
                .notEmptyIn(StoreZoneDO::getZoneCode, query.getZoneCodeList())
                .notEmptyEq(StoreZoneDO::getState, query.getState());
        if (StrUtil.isNotBlank(query.getSearchContent())) {
            wrapper.and(w -> w.eq(StoreZoneDO::getZoneCode, query.getSearchContent())
                    .or()
                    .like(StoreZoneDO::getZoneName, query.getSearchContent()));
        }
        wrapper.orderByDesc(StoreZoneDO::getId);
        wrapper.orderBy(query);
        return wrapper;
    }
}
