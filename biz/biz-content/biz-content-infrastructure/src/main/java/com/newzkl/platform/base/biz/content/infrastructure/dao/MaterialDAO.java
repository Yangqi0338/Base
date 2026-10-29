package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import com.newzkl.platform.base.biz.content.model.material.MaterialQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

/**
 * 素材数据访问
 *
 * @author Reach
 */
public interface MaterialDAO extends BaseMapper<MaterialDO> {

    /**
     * 构建当前账号素材的更新条件
     *
     * @param accountId 账号 ID
     * @param materialNo 素材业务号
     * @return 同时限定账号与素材号的更新条件
     */
    default LambdaUpdateWrapper<MaterialDO> getUpdateLw(Long accountId, String materialNo) {
        return new LambdaUpdateWrapper<MaterialDO>(MaterialDO.class)
                .eq(MaterialDO::getAccountId, accountId)
                .eq(MaterialDO::getMaterialNo, materialNo);
    }

    /**
     * 构建素材查询条件
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<MaterialDO> getLw(MaterialQuery query) {
        BaseLambdaQueryWrapper<MaterialDO> wrapper = new BaseLambdaQueryWrapper<>(MaterialDO.class);
        wrapper.eq(MaterialDO::getAccountId, query.getAccountId());
        wrapper.eq(query.getMediaType() != null, MaterialDO::getMediaType, query.getMediaType());
        wrapper.notEmptyEq(MaterialDO::getMaterialNo, query.getMaterialNo());
        wrapper.notEmptyEq(MaterialDO::getBizType, query.getBizType());
        if (query.getUrls() != null && !query.getUrls().isEmpty()) {
            wrapper.in(MaterialDO::getUrl, query.getUrls());
        }
        if (query.getSourceBizNos() != null && !query.getSourceBizNos().isEmpty()) {
            wrapper.isNotNull(MaterialDO::getSourceBizNo);
            wrapper.in(MaterialDO::getSourceBizNo, query.getSourceBizNos());
        }
        wrapper.notEmptyIn(MaterialDO::getId, query.getIdList());
        if (Boolean.TRUE.equals(query.getOrderByIdDesc())) {
            wrapper.orderByDesc(MaterialDO::getId);
        }
        wrapper.orderBy(query);
        return wrapper;
    }
}
