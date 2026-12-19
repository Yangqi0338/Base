package com.newzkl.platform.base.biz.order.facade;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.facade.model.api.order.*;
import com.newzkl.platform.base.biz.order.facade.model.hdh.OrderCallbackRequest;
import com.newzkl.platform.base.biz.order.facade.model.order.*;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 订单facade
 *
 * @author KC
 * @date
 */
public interface OrderFacade {
     /**
      * API-订单创建
      * @param rpcReq 渠道商ID(鉴权上下文) + 下单参数
      * @return 下单结果
      */
     ApiOrderRes apiSubmitOrder(ApiOrderSubmitRpcReq rpcReq);
     /**
      * API-订单列表
      * @param rpcQuery 渠道商ID(鉴权上下文) + 订单列表查询参数
      * @return 订单分页
      */
     Page<ApiOrderVO> apiList(ApiOrderListRpcQuery rpcQuery);
     /**
      * API-订单详情
      * @param rpcQuery 渠道商ID(鉴权上下文) + 外部订单号
      * @return 订单详情
      */
     ApiOrderAggVO apiDetail(ApiOrderDetailRpcQuery rpcQuery);
     /**
      * API-订单确认收货
      * @param rpcReq 渠道商ID(鉴权上下文) + 确认收货参数
      */
     void apiConfirm(ApiOrderConfirmRpcReq rpcReq);
     /**
      * API-订单运费
      * @param rpcQuery 渠道商ID(鉴权上下文) + 运费计算参数
      * @return 运费
      */
     Long apiFreight(ApiOrderFreightRpcQuery rpcQuery);
     /**
      * API-订单状态
      * @param rpcQuery 渠道商ID(鉴权上下文) + 外部订单号列表
      * @return 订单状态列表
      */
     List<OrderStateVO> apiOrderState(ApiOrderStateRpcQuery rpcQuery);
     /**
      * 交易单关系
      *
      * @param rpcQuery 交易单号 + SPU ID
      * @return 交易单关系
      */
     OrderRelationVO orderRelation(OrderRelationRpcQuery rpcQuery);

    /**
     * 会员支付成功推进订单
     *
     * <p>逐单把 C 端待付款流转为渠道商待付款并写状态记录; 处于其他状态(如已关闭)的订单不流转、不写记录</p>
     *
     * @param rpcReq 交易单号列表
     * @return 全部订单均完成流转返回 {@code true}; 列表为空或任一订单未流转返回 {@code false}
     */
    boolean orderMemberPay(OrderMemberPayRpcReq rpcReq);

    /**
     * 保存订单状态记录
     * @param orderStateRecordRPC 订单状态记录RPC传输模型
     */
    void save(OrderStateRecordRPC orderStateRecordRPC);

    /**
     * 会订货订单状态回调处理
     *
     * @param callbackRequest 回调请求参数 (含外部订单号 + 三方状态码 + 包裹列表)
     * @return 处理成功返回 {@code true}, 否则 {@code false}
     */
    boolean handleStatusCallback(OrderCallbackRequest callbackRequest);

    /**
     * 按订单主键反查交易单号
     *
     * @param rpcQuery 订单主键列表
     * @return orderId → 交易单号, 未命中的主键不出现在结果中
     */
    Map<Long, String> getOrderNo(OrderIdRpcQuery rpcQuery);

    /**
     * 按交易单号反查订单主键
     *
     * @param rpcQuery 交易单号列表
     * @return orderNo → 订单主键, 未命中的单号不出现在结果中
     */
    Map<String, Long> getOrderId(OrderNoRpcQuery rpcQuery);

    /**
     * 批量查询订单归属渠道商
     *
     * @param rpcQuery 订单主键列表
     * @return orderId → channelId(渠道分销来源), 无渠道来源的订单 value 为 null
     */
    Map<Long, Long> getOrderChannelId(OrderIdRpcQuery rpcQuery);

    /**
     * 按订单主键查询单个订单的整单聚合
     *
     * <p>一次返回订单级归属与商品行, 由调用方从聚合中取所需字段; 事件等对外负载仍需自行裁剪</p>
     *
     * @param rpcQuery 订单主键查询
     * @return 订单聚合; 查询条件为空时返回 null, 多个主键抛业务异常
     */
    OrderAggRpcRes orderAggVO(OrderIdRpcQuery rpcQuery);

    /**
     * 按订单主键查分佣基础信息
     *
     * <p>分佣消费侧取报单人/应付金额/活动ID/结算节点 最小字段集; 订单不存在返回 null</p>
     *
     * @param rpcQuery 订单主键查询
     * @return 分佣基础信息, 订单不存在返回 null
     */
    OrderCommissionRpcRes orderCommissionBase(OrderIdRpcQuery rpcQuery);

    /**
     * 按结算单主键反查订单主键集
     *
     * <p>结算完成事件为供应商月度聚合维度, 订阅方经此展开为订单维度; 结算单无归属订单返回空集</p>
     *
     * @param rpcQuery 结算单主键查询
     * @return 订单主键集 (去重), 无归属订单返回空集
     */
    List<Long> orderIdsBySettleRecord(SettleRecordOrderRpcQuery rpcQuery);

    /**
     * 按订单状态批量计数(按归属渠道商)
     *
     * <p>一次调用返回各指定状态的订单数, 状态集为空或账号为空时返回空 Map。
     * 未命中的状态计数为 0</p>
     *
     * @param rpcQuery 归属渠道商账号ID + 需计数的订单状态集
     * @return 订单状态 → 订单数
     */
    Map<OrderEnum.State, Long> countOrderByState(OrderStateCountRpcQuery rpcQuery);

    /**
     * 按退款状态批量计数(按归属渠道商)
     *
     * <p>一次调用返回各指定状态的售后单数, 状态集为空或账号为空时返回空 Map。
     * 未命中的状态计数为 0</p>
     *
     * @param rpcQuery 归属渠道商账号ID + 需计数的退款状态集
     * @return 退款状态 → 售后单数
     */
    Map<RefundEnum.State, Long> countRefundByState(RefundStateCountRpcQuery rpcQuery);

    /**
     * 按会员账号批量统计累计成交
     *
     * <p>成交口径: 会员订单且已支付(pay_time 非空), 一单计一笔, 金额取会员实付 pay_amount,
     * 不扣退款, 不按时间周期拆分</p>
     *
     * @param rpcQuery 会员账号ID列表
     * @return 会员累计成交笔数与金额列表, 无成交会员不返回
     */
    List<MemberDealStatRpcVO> memberDealStats(MemberDealStatRpcQuery rpcQuery);

    /**
     * 按会员账号查当前持有的有效订单覆盖的铺货行
     *
     * <p>活动商品卡「是否买过」角标用; 有效订单 = 已支付且未关闭, 待付款与已关闭不算</p>
     *
     * @param rpcQuery 会员账号ID + 铺货 SPU 行 ID 集
     * @return 已购铺货行 ID 集 (入参子集, 去重), 无已购返回空集
     */
    Set<Long> purchasedStoreGoodsIds(PurchasedStoreGoodsRpcQuery rpcQuery);
}
