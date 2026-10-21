package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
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
     * Base 已删除的筛选 (marketId / relationType / customType / goodsType / specType /
     * minPricingNum / saleNum 区间) 连同 {@code SpuQuery} 字段一并清理, 不再拼无效条件。</p>
     *
     * <p>供应商名称 (accountName) 不做账号表子查询: 名称在创建/修改时快照进
     * {@code spu.expand.accountName}, 读侧直接回显; 查询条件按 expand JSON 精确匹配兜底
     * (商品维度筛选入口未在契约中提供 accountName, 故不接线)。</p>
     *
     * <p>排序沿用中台 {@code BaseLambdaQueryWrapper.orderBy(QuerySupport)}, 由查询对象携带排序字段;
     * 调用方未指定排序时按主键倒序兜底, 保证翻页稳定。</p>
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
        // 利润区间: 无独立列, 按 (unit_price - sale_price) 计算, 列存分
        if (query.getProfitStart() != null) {
            wrapper.apply("(unit_price - sale_price) >= {0}", query.getProfitStart().getCent());
        }
        if (query.getProfitEnd() != null) {
            wrapper.apply("(unit_price - sale_price) <= {0}", query.getProfitEnd().getCent());
        }
        // 排序由查询对象携带 sortField/sortMode, 不参与条件链(返回值类型不同)
        wrapper.orderBy(query);
        // 分页稳定: 无显式排序时按主键倒序, 避免 MySQL 无 ORDER BY 时翻页重复/漏行
        if (CollUtil.isEmpty(query.getSortField())) {
            wrapper.orderByDesc(SpuDO::getId);
        }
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
