package com.newzkl.platform.base.biz.order.infrastructure.dao.order;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.newzkl.platform.base.biz.order.infrastructure.entity.OrderDO;
import com.newzkl.platform.base.biz.order.model.dto.MemberDealStatDTO;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.TimeQuery;
import com.newzkl.platform.base.common.ddd.model.res.GroupCountRes;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
* 订单
* @author KC
*/
@Mapper
public interface OrderDAO extends BaseMapper<OrderDO> {

    /**
     * 按查询分组统计订单状态数量
     *
     * @param wrapper MP 条件包装器
     * @param query   订单查询条件(携带 fieldSQL/groupSQL)
     * @return 分组计数
     */
    List<Map<String, Object>> countMapWithOrderByQuery(@Param(Constants.WRAPPER) AbstractWrapper<?, ?, ?> wrapper, @Param("query") OrderQuery query);

    /**
     * 按时间分组统计订单数与金额
     *
     * @param timeQuery 时间区间查询
     * @return 分组统计
     */
    List<GroupCountRes> orderCount(@Param("query") TimeQuery timeQuery);

    /**
     * 按会员账号批量统计累计成交
     *
     * @param memberIdList 会员账号ID列表
     * @param orderType    订单类型编码
     * @return 按会员账号聚合的累计成交笔数与金额, 无成交会员不返回
     */
    List<MemberDealStatDTO> memberDealStats(@Param("memberIdList") List<Long> memberIdList,
                                            @Param("orderType") Integer orderType);

    /**
     * 构建交易单查询条件
     *
     * @param orderQuery 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<OrderDO> getLw(OrderQuery orderQuery) {
        BaseLambdaQueryWrapper<OrderDO> wrapper = new BaseLambdaQueryWrapper<OrderDO>()
                .notEmptyIn(OrderDO::getId, orderQuery.getIdList())
                .notEmptyEq(OrderDO::getOrderType, orderQuery.getOrderType())
                .notEmptyIn(OrderDO::getSpuId, orderQuery.getSpuIdList())
                .notEmptyIn(OrderDO::getChannelId, orderQuery.getChannelIdList())
                .notEmptyIn(OrderDO::getSupplierId, orderQuery.getSupplierIdList())
                .notEmptyIn(OrderDO::getMemberId, orderQuery.getMemberIdList())
                .notEmptyIn(OrderDO::getId, orderQuery.getOrderIdList())
                .notEmptyIn(OrderDO::getOrderNo, orderQuery.getOrderNoList())
                .notEmptyEq(OrderDO::getStoreId, orderQuery.getStoreId())
                .notEmptyIn(OrderDO::getOutOrderNo, orderQuery.getOutOrderNoList())
                .notEmptyIn(OrderDO::getOrderState, orderQuery.getOrderStateList())
                .notEmptyEq(OrderDO::getShowDelFlag, orderQuery.getShowDelFlag())
                .between(OrderDO::getCreateTime, orderQuery.getCreateTime())
                .between(OrderDO::getPayTime, orderQuery.getPayTime())
                .jsonLike(OrderDO::getSpuInfoList, "name", true, StrUtil.trim(orderQuery.getSpuName()))
                ;
        // channelType 在快照里是数字, JSON_SEARCH 只搜字符串, 故用 JSON_CONTAINS 等值匹配
        if (orderQuery.getSpuChannelType() != null) {
            wrapper.apply("JSON_CONTAINS(spu_info_list, JSON_OBJECT('channelType', {0}))",
                    orderQuery.getSpuChannelType().getCode());
        }
        wrapper.orderBy(orderQuery);
        return wrapper;
    }
}