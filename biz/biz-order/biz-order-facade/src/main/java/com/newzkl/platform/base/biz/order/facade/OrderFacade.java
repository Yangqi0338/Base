package com.newzkl.platform.base.biz.order.facade;




import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.facade.model.api.order.*;
import com.newzkl.platform.base.biz.order.facade.model.hdh.OrderCallbackRequest;
import com.newzkl.platform.base.biz.order.facade.model.order.*;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * @author niu
 * @description: 订单facade
 * @date 2023/4/28 10:54
 */
public interface OrderFacade {
     /**
      * API-订单创建
      * @param accountId
      * @param orderReq
      * @return
      */
     ApiOrderRes apiSubmitOrder(Long accountId, ApiOrderSubmitReq orderReq);
     /**
      * API-订单列表
      * @param accountId
      * @param spuOrderQuery
      * @return
      */
     Page<ApiOrderVO> apiList(Long accountId, ApiOrderReq spuOrderQuery);
     /**
      * API-订单详情
      * @param accountId
      * @param outOrderNo
      * @return
      */
     ApiOrderAggVO apiDetail(Long accountId, String outOrderNo);
     /**
      * API-订单确认收货
      * @param accountId
      * @param confirmReq
      */
     void apiConfirm(Long accountId, ApiOrderConfirmReq confirmReq);
     /**
      * API-订单运费
      * @param accountId
      * @param orderReq
      * @return
      */
     Long apiFreight(Long accountId, ApiOrderFreightReq orderReq);
     /**
      * API-订单状态
      * @param accountId
      * @param outOrderNoList
      * @return
      */
     List<OrderStateVO> apiOrderState(Long accountId, List<String> outOrderNoList);
     /**
      * 交易单关系
      *
      * @param orderNo
      * @param spuId
      * @return
      */
     OrderRelationVO orderRelation(String orderNo, Long spuId);

     /**
      * 订单渠道商支付
      *
      * <p>钱包扣减主体按 identity 区分渠道商(CHANNEL)/脉脉通渠道商(MMT_CHANNEL)</p>
      *
      * @param identity 支付单身份(余额扣减钱包主体)
      * @param orderNo
      */
     void orderChannelPay(AccountEnum.Identity identity, String orderNo);

    /**
     * 批量修改订单状态
     *
     * @param orderNoList
     */
    void orderMemberPay(List<String> orderNoList);

    /**
     * 保存订单状态记录
     * @param orderStateRecordRPC 订单状态记录RPC传输模型
     */
    void save(OrderStateRecordRPC orderStateRecordRPC);

    /**
     * 会订货订单状态回调处理
     *
     * <p>三方(会订货/HDH)推送订单状态变更, 经本方法完成: 外部订单号解析 → 三方状态码映射我方状态码
     * → 订单状态机校验转换 → (到货态)按外部SKU反查内部SKU执行发货。</p>
     *
     * <p>跨域边界: 订单业务属 biz-order 域, 故回调编排落本 facade。三方渠道插件(plugin-hdh)
     * 仅经本契约转发, 不直连订单 domain。</p>
     *
     * @param callbackRequest 回调请求参数 (含外部订单号 + 三方状态码 + 包裹列表)
     * @return 处理成功返回 {@code true}, 否则 {@code false}
     */
    boolean handleStatusCallback(OrderCallbackRequest callbackRequest);

    Map<Long, String> getOrderNo(List<Long> orderId);

    /**
     * 按交易单号反查订单主键
     *
     * @param orderNo 交易单号集合 (order 表 order_no)
     * @return orderNo → 订单主键, 未命中的单号不出现在结果中
     */
    Map<String, Long> getOrderId(List<String> orderNo);

    /**
     * 批量查询订单归属渠道商
     *
     * @param orderId 订单主键集合
     * @return orderId → channelId(渠道分销来源), 无渠道来源的订单 value 为 null
     */
    Map<Long, Long> getOrderChannelId(List<Long> orderId);

    /**
     * 按订单状态批量计数(按归属渠道商)
     *
     * <p>一次调用返回各指定状态的订单数, 状态集为空或账号为空时返回空 Map。
     * 未命中的状态计数为 0</p>
     *
     * @param accountId  归属渠道商账号ID
     * @param orderStates 需计数的订单状态集
     * @return 订单状态 → 订单数
     */
    Map<OrderEnum.State, Long> countOrderByState(Long accountId, Collection<OrderEnum.State> orderStates);

    /**
     * 按退款状态批量计数(按归属渠道商)
     *
     * <p>一次调用返回各指定状态的售后单数, 状态集为空或账号为空时返回空 Map。
     * 未命中的状态计数为 0</p>
     *
     * @param accountId   归属渠道商账号ID
     * @param refundStates 需计数的退款状态集
     * @return 退款状态 → 售后单数
     */
    Map<RefundEnum.State, Long> countRefundByState(Long accountId, Collection<RefundEnum.State> refundStates);
}
