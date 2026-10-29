package com.newzkl.platform.base.biz.order.infrastructure.dao.order;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.order.infrastructure.entity.DeliverDO;
import com.newzkl.platform.base.biz.order.model.req.query.DeliverQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
* 发货单
* @author KC
*/
@Mapper
@Repository
public interface DeliverDAO extends BaseMapper<DeliverDO> {

    default BaseLambdaQueryWrapper<DeliverDO> getLw(DeliverQuery deliverQuery) {
        BaseLambdaQueryWrapper<DeliverDO> wrapper = new BaseLambdaQueryWrapper<DeliverDO>()
                .notEmptyIn(DeliverDO::getOrderNo, deliverQuery.getOrderNoList());
        wrapper.orderBy(deliverQuery);
        return wrapper;
    }
}