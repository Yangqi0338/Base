package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

/**
 * 素材数据访问
 *
 * @author Reach
 */
public interface MaterialDAO extends BaseMapper<MaterialDO> {
    /**
     * 构建素材查询条件
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<MaterialDO> getLw(MaterialQuery query) {
        BaseLambdaQueryWrapper<MaterialDO> wrapper = new BaseLambdaQueryWrapper<>(MaterialDO.class);
        wrapper.notEmptyIn(MaterialDO::getAccountId, query.getAccountIdList());
        wrapper.notEmptyEq(MaterialDO::getMediaType, query.getMediaType());
        wrapper.notEmptyEq(MaterialDO::getSource, query.getSource());
        wrapper.notEmptyLike(MaterialDO::getName, query.getName());
        wrapper.notEmptyEq(MaterialDO::getBizType, query.getBizType());
        wrapper.isNull(CommonEnum.YesOrNo.YES == query.getIsNormal(), MaterialDO::getBizType);
        wrapper.notEmptyIn(MaterialDO::getMaterialNo, query.getMaterialNoList());
        wrapper.notEmptyIn(MaterialDO::getUrl, query.getUrls());
        if (query.getSourceBizNos() != null && !query.getSourceBizNos().isEmpty()) {
            wrapper.isNotNull(MaterialDO::getSourceBizNo);
            wrapper.in(MaterialDO::getSourceBizNo, query.getSourceBizNos());
        }
        wrapper.notEmptyIn(MaterialDO::getId, query.getIdList());
        wrapper.notEmptyIn(MaterialDO::getAuditState, query.getAuditStateList());
        wrapper.notEmptyEq(MaterialDO::getFolderId, query.getFolderId());
        wrapper.notEmptyEq(MaterialDO::getScene, query.getScene());
        wrapper.orderBy(query);
        return wrapper;
    }
}
