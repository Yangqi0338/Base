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
     * <p>按供应商 / 归属日期 / 结算单类型过滤 (9402: 结算单按日期归档)。</p>
     *
     * @param query 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<SettleRecordDO> getLw(SettleRecordQuery query) {
        BaseLambdaQueryWrapper<SettleRecordDO> wrapper = new BaseLambdaQueryWrapper<SettleRecordDO>()
                .notNullEq(SettleRecordDO::getSupplierId, query.getSupplierId())
                .notNullEq(SettleRecordDO::getSettleDate, query.getSettleDate())
                .notNullEq(SettleRecordDO::getRecordType, query.getRecordType());
        wrapper.orderBy(query);
        return wrapper;
    }
}
