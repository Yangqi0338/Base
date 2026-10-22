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
     * 构建素材查询条件 (媒体类型以码值落库)
     *
     * <p>原 {@code getLwByPage}、{@code getLwByAccount}、{@code getLwByUrls}、
     * {@code getLwBySourceBizNos}、{@code getLwByMaterialNo} 与 {@code getLwByIdList} 的条件已并入
     * {@link MaterialQuery}: 账号恒按等值隔离; 媒体类型、素材业务号、地址集合、来源业务号集合、
     * 主键集合为空时不追加条件; 主键倒序由 {@link MaterialQuery#getOrderByIdDesc()} 显式开启,
     * 账号/业务号/集合查询维持原无排序语义。</p>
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
        return wrapper;
    }
}
