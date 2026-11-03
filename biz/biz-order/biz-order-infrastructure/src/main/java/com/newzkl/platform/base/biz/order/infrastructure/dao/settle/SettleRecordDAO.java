package com.newzkl.platform.base.biz.order.infrastructure.dao.settle;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SettleRecordDO;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 结算记录表 DAO
 *
 * @author KC
 */
@Mapper
public interface SettleRecordDAO extends BaseMapper<SettleRecordDO> {

    /**
     * 构建结算记录查询条件
     *
     * <p>按主键集合 / 供应商 / 归属日期 / 结算单类型 / 已结算状态过滤
     * (9402: 结算单按日期归档)。主键集合供 job 单条 CAS 结算与批量更新复用,
     * 已结算状态供"仅未结算单可标记"的门禁条件表达。</p>
     *
     * @param query 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<SettleRecordDO> getLw(SettleRecordQuery query) {
        BaseLambdaQueryWrapper<SettleRecordDO> wrapper = new BaseLambdaQueryWrapper<SettleRecordDO>()
                .notEmptyIn(SettleRecordDO::getId, query.getIdList())
                .notNullEq(SettleRecordDO::getSupplierId, query.getSupplierId())
                .notNullEq(SettleRecordDO::getSettleDate, query.getSettleDate())
                .notNullEq(SettleRecordDO::getRecordType, query.getRecordType())
                .notNullEq(SettleRecordDO::getSettled, query.getSettled());
        wrapper.orderBy(query);
        return wrapper;
    }
}
