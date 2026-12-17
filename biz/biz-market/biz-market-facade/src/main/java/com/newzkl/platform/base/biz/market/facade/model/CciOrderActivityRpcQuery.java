package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 活动订单关联查询入参
 *
 * <p>订单守卫 (取消/售后) 与分佣记录按订单 ID 集批量取活动关联数据</p>
 *
 * @author noah
 */
@Data
public class CciOrderActivityRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 订单ID集合
     * @ext order 主键集, 结果按 orderId 去重映射
     */
    private List<Long> orderIdList;

    /**
     * 构建查询入参
     *
     * @param orderIdList 订单ID集合
     * @return 查询入参
     */
    public static CciOrderActivityRpcQuery of(List<Long> orderIdList) {
        CciOrderActivityRpcQuery query = new CciOrderActivityRpcQuery();
        query.setOrderIdList(orderIdList);
        return query;
    }
}
