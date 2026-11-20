package com.newzkl.platform.base.biz.sys.infrastructure.dao;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.sys.infrastructure.entity.AppVersionDO;
import com.newzkl.platform.base.biz.sys.model.appversion.query.AppVersionQuery;
import org.apache.ibatis.annotations.Mapper;

/**
 * app 版本 DAO
 *
 * @author fang
 */
@Mapper
public interface AppVersionDAO extends BaseMapper<AppVersionDO> {

    /**
     * 构建 app 版本查询条件
     *
     * @param query 查询条件
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<AppVersionDO> getLw(AppVersionQuery query) {
        BaseLambdaQueryWrapper<AppVersionDO> wrapper = new BaseLambdaQueryWrapper<AppVersionDO>()
                .notEmptyEq(AppVersionDO::getAppCode, query.getAppCode())
                .notEmptyEq(AppVersionDO::getAppName, query.getAppName());
        wrapper.orderBy(query);
        return wrapper;
    }
}
