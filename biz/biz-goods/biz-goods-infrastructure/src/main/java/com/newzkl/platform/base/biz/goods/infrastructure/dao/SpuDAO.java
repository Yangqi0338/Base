package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * spu
 *
 * @author fang
 */
@Mapper
@Repository
public interface SpuDAO extends BaseMapper<SpuDO> {

    /**
     * 构建 SPU 通用条件包装器
     *
     * @param query SPU 查询, 可为 null
     * @return 条件包装器, 恒非 null
     */
    default BaseLambdaQueryWrapper<SpuDO> getLw(SpuQuery query) {
        BaseLambdaQueryWrapper<SpuDO> wrapper = new BaseLambdaQueryWrapper<>(SpuDO.class);
        if (query == null) {
            return wrapper;
        }
        wrapper.notEmptyIn(SpuDO::getId, query.getIdList())
                .notEmptyIn(SpuDO::getAccountId, query.getAccountIdList())
                .notEmptyIn(SpuDO::getCode, query.getCodeList())
                .notEmptyIn(SpuDO::getCategoryId, query.getCategoryIdList())
                .notEmptyIn(SpuDO::getState, query.getStateList())
                .notEmptyIn(SpuDO::getAuditState, query.getAuditStateList())
                .notEmptyLike(SpuDO::getName, query.getName())
                .notEmptyLike(SpuDO::getTitle, query.getTitle())
                .notEmptyEq(SpuDO::getDeliverTimeType, query.getDeliverTimeType())
                .notEmptyEq(SpuDO::getChannelType, query.getChannelType())
                .notEmptyEq(SpuDO::getIdentity, query.getIdentity())
                .notEmptyEq(SpuDO::getBrandId, query.getBrandId())
                .notEmptyEq(SpuDO::getFreightTemplateId, query.getFreightTemplateId())
                .notEmptyEq(SpuDO::getPlatformType, query.getPlatformType())
                .notEmptyEq(SpuDO::getOutSpuId, query.getOutSpuId())
                .between(SpuDO::getSupplyPrice, query.getSupplyPriceStart(), query.getSupplyPriceEnd())
                .between(SpuDO::getSalePrice, query.getSalePriceStart(), query.getSalePriceEnd())
                .between(SpuDO::getCreateTime, query.getCreateTime());
        if (query.getPlatformAuditFlag() == CommonEnum.YesOrNo.NO) {
            wrapper.and(p -> p.eq(SpuDO::getPlatformAuditFlag, CommonEnum.YesOrNo.NO)
                    .or().isNull(SpuDO::getPlatformAuditFlag));
        } else if (query.getPlatformAuditFlag() == CommonEnum.YesOrNo.YES) {
            wrapper.eq(SpuDO::getPlatformAuditFlag, CommonEnum.YesOrNo.YES);
        }
        // 利润区间: 无独立列, 按 (unit_price - sale_price) 计算, 列存分
        if (query.getProfitStart() != null) {
            wrapper.apply("(unit_price - sale_price) >= {0}", query.getProfitStart().getCent());
        }
        if (query.getProfitEnd() != null) {
            wrapper.apply("(unit_price - sale_price) <= {0}", query.getProfitEnd().getCent());
        }
        // 排序由查询对象携带 sortField/sortMode, 不参与条件链(返回值类型不同)
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 构建 SPU 游标分页条件
     *
     * @param lastSpuId 上一页最后一条 SPU 主键, 可为 null
     * @param limit     单页最大条数
     * @return 条件包装器, 恒非 null
     */
    default BaseLambdaQueryWrapper<SpuDO> getLwByPageSuccAuditSpuIds(Long lastSpuId, int limit) {
        BaseLambdaQueryWrapper<SpuDO> wrapper = new BaseLambdaQueryWrapper<>(SpuDO.class);
        wrapper.notEmptyEq(SpuDO::getAuditState, AuditEnum.State.SUCCESS);
        wrapper.gt(SpuDO::getId, lastSpuId == null ? 0L : lastSpuId);
        wrapper.orderByAsc(SpuDO::getId);
        wrapper.last("limit " + limit);
        return wrapper;
    }
}
