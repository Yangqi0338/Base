package com.newzkl.platform.base.biz.sys.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.sys.infrastructure.entity.FolderDO;
import com.newzkl.platform.base.biz.sys.model.folder.query.FolderQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文件夹 DAO
 *
 * @author KC
 */
@Mapper
public interface FolderDAO extends BaseMapper<FolderDO> {

    /**
     * 构建文件夹查询条件
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<FolderDO> getLw(FolderQuery query) {
        BaseLambdaQueryWrapper<FolderDO> wrapper = new BaseLambdaQueryWrapper<>(FolderDO.class)
                .notEmptyIn(FolderDO::getId, query.getIdList())
                .notEmptyIn(FolderDO::getAccountId, query.getAccountIdList())
                .notEmptyEq(FolderDO::getType, query.getType())
                .notEmptyEq(FolderDO::getName, query.getName())
                .notEmptyEq(FolderDO::getIsDefault, query.getIsDefault());
        wrapper.orderBy(query);
        return wrapper;
    }
}
