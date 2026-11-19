package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialRelationDO;
import com.newzkl.platform.base.biz.content.model.query.MaterialRelationQuery;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 素材关联 DAO
 *
 * @author KC
 */
@Mapper
public interface MaterialRelationDAO extends BaseMapper<MaterialRelationDO> {

    /**
     * 构建按业务对象查询的关联条件 (顺序升序)
     *
     * @param query  查询query
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<MaterialRelationDO> getLw(MaterialRelationQuery query) {
        BaseLambdaQueryWrapper<MaterialRelationDO> wrapper = new BaseLambdaQueryWrapper<>(MaterialRelationDO.class)
                .notEmptyEq(MaterialRelationDO::getType, query.getBizType())
                .notEmptyIn(MaterialRelationDO::getBizId, query.getBizIds())
                .notEmptyIn(MaterialRelationDO::getMaterialId, query.getMaterialIds())
                ;
        wrapper.orderBy(query);
        return wrapper;
    }
}
