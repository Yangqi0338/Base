package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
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
     * <p>accountIdList 承接旧口径的 supplierIdList (同一列 account_id)。
     * marketId / relationType / type / profit 区间涉及市场关联表, 不在本包装器覆盖范围。
     * 排序沿用中台 {@code BaseLambdaQueryWrapper.orderBy(QuerySupport)}, 由查询对象携带排序字段。</p>
     *
     * <p>原 {@code getLwByChannelTypeAndOutSpuId} 与 {@code getLwByIdList} 已并入:
     * channelType / outSpuId / idList 均为 {@link SpuQuery} 字段, 条件语义逐字保留。</p>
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
                .notEmptyEq(SpuDO::getOutSpuId, query.getOutSpuId())
                .between(SpuDO::getSupplyPrice, query.getSupplyPriceStart(), query.getSupplyPriceEnd())
                .between(SpuDO::getSalePrice, query.getSalePriceStart(), query.getSalePriceEnd())
                .between(SpuDO::getCreateTime, query.getCreateTime());
        // 排序由查询对象携带 sortField/sortMode, 不参与条件链(返回值类型不同)
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 构建 SPU 游标分页条件
     *
     * <p>保留独立方法, 不并入 {@link #getLw(SpuQuery)}: 固定 limit 与主键升序游标,
     * 且首页 lastSpuId 为 null 时按 0 处理, 属固定 SQL 修饰与专用分页语义。</p>
     *
     * <p>商品池口径: 只取审核通过的商品, 其余商品不会有向量点;
     * 游标按主键升序, 首页传 0。</p>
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
