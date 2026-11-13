package com.newzkl.platform.base.biz.order.application.service;



import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderRelationVO;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateVO;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.*;

import java.util.List;
import java.util.Map;

/**
 * @author KC
 * 
 * @date
 */
public interface QueryService {
    /**
     * 交易单聚合值对象
     * @param orderNo
     * @return
     */
    OrderRes orderAggVO(String orderNo);
    /**
     * 交易单聚合分页
     * @param orderQuery
     * @return
     */
    Page<OrderRes> orderAggVOList(OrderQuery orderQuery);
    /**
     * 交易单用户关系信息
     *
     * @param orderNo
     * @param spuId
     * @return
     */
    OrderRelationVO orderRelation(String orderNo, Long spuId);
    /**
     * 用户订单状态
     * @param accountId
     * @param orderNoList
     * @return
     */
    List<OrderStateVO> accountOrderState(Long accountId, List<String> orderNoList);
    /**
     * 订单号列表
     * @param orderQuery
     * @return
     */
    List<String> orderNoList(OrderQuery orderQuery);
    /**
     * 订单列表
     * @param orderQuery
     * @return
     */
    Page<OrderVO> orderVOList(OrderQuery orderQuery);
    /**
     * SKU订单列表
     * @param orderQuery
     * @return
     */
    Page<SkuOrderVO> skuOrderVOList(SkuOrderQuery orderQuery);

    Map<Long, List<DeliverVO>> orderDeliverInfo(String orderNo);
    /**
     * 结算单关联的订单维度结算行
     *
     * @param settleRecordId 结算记录主键
     * @return 结算行列表 (行粒度=订单×SPU×供应商, 各行带交易单号), 无关联行返回空集合
     */
    List<SettleOrder> settleOrderListByRecord(Long settleRecordId);
}
