package com.newzkl.platform.base.biz.order.domain.adapt.repository;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderRelationVO;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateVO;
import com.newzkl.platform.base.biz.order.model.dto.*;
import com.newzkl.platform.base.biz.order.model.req.MemberOrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.SkuOrderCommand;
import com.newzkl.platform.base.biz.order.model.req.query.DeliverQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderStateRecordQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.res.AlreadyDeliverRes;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
* 订单
* @author KC
*/
public interface OrderRepository {
    /**
     * 订单-实体
     * @param query
     * @return
     */
    OrderDTO order(OrderQuery query);
    /**
     * 订单-列表
     * @param orderQuery
     * @return
     */
    Page<OrderDTO> orderList(OrderQuery orderQuery);
    /**
     * SKU订单列表
     * @param orderQuery
     * @return
     */
    Page<SkuOrderDTO> skuOrderList(SkuOrderQuery orderQuery);

    /**
     * SKU订单列表-按交易单号集合(不分页)
     * @param orderNoList 交易单号集合
     * @return SKU订单列表
     */
    List<SkuOrderDTO> skuOrderListByOrderNos(List<String> orderNoList);

    int updateSkuRefundingCount(String orderNo, Long skuId, Integer count);

    /**
     * 更新交易单「是否有售后」标志
     *
     * @param orderNo 交易单号
     * @param refund  是否有售后
     * @return 影响行数
     */
    int updateOrderRefund(String orderNo, CommonEnum.YesOrNo refund);

    List<SkuRefundDTO> skuRefundResList(String orderNo, List<Long> skuIds);

    /**
     * 交易单状态数量count
     *
     * @param orderQuery 查询条件
     * @return 状态-数量映射
     */
    Map<OrderEnum.State, Integer> stateCountMap(OrderQuery orderQuery);

    /**
     * 交易单聚合值对象
     * @param orderNO 交易单号
     * @return 交易单聚合
     */
    /**
     * 批量修改订单状态
     *
     * 
     *
     * @param orderNoList 交易单ID列表
     * @param sourceState 原状态
     * @param toState 目标状态
     * @param orderExt 订单拓展信息, 可为 null
     * @return 影响行数
     */
    int batchUpdateOrderState(List<String> orderNoList, OrderEnum.State sourceState, OrderEnum.State toState, OrderExt orderExt);
    /**
     * 批量修改Sku订单状态
     * @param skuOrderNoList
     * @param sourceState
     * @param toState
     * @param skuOrderCommand
     */
    int batchUpdateSkuOrderState(List<String> skuOrderNoList, OrderEnum.State sourceState, OrderEnum.State toState, SkuOrderCommand skuOrderCommand);
    int batchUpdateSkuOrderState(List<String> orderNoList, OrderEnum.State sourceState, OrderEnum.State toState);

    List<OrderStateVO> accountOrderState(Long accountId, List<String> orderNoList);

    OrderRelationVO orderRelation(String orderNo, Long spuId);

    /**
     * SKU 售后通过: 按本售后单数量移位售后中→已售后, 全退置 CLOSE
     *
     * @param skuOrderNo SKU 订单号
     * @param count      本售后单退款数量
     * @return 影响行数, 0 表示超退被拦截
     */
    int skuOrderEditForRefundPass(String skuOrderNo, Integer count);

    /**
     * SKU 售后关闭/拒绝: 释放本售后单占用的售后中数量
     *
     * @param skuOrderNo SKU 订单号
     * @param count      本售后单数量
     * @return 影响行数
     */
    int skuOrderEditForRefundClose(String skuOrderNo, Integer count);

    int skuOrderSave(SkuOrderDTO sku, SkuOrderQuery skuQuery);

    int skuOrderSave(List<SkuOrderDTO> spuList);

    List<AlreadyDeliverRes> getAlreadyDeliverResList(String orderNo, List<Long> skuIds);

    boolean deliverSave(Deliver deliver);

    /**
     * 累加SKU发货数量
     *
     * @param orderNo 交易单号
     * @param deliverItem 发货明细
     * @return 影响行数
     */
    int updateSkuDeliverCount(String orderNo, DeliverItemVO deliverItem);

    List<String> querySkuOrderNoList(String orderNo, List<Long> skuIdList);

    boolean orderSave(OrderDTO orderEdit);

    /**
     * 保存预支付单
     * @param order
     * @param memberOrderCreateCommand
     */
    void savePrePayOrder(OrderCreateRes order, MemberOrderCreateCommand memberOrderCreateCommand);

    /**
     * 获取C端用户预支付单
     * @param memberOrderCreateCommand
     * @return
     */
    OrderCreateRes getPrePayOrder(MemberOrderCreateCommand memberOrderCreateCommand);

    /**
     * 删除预支付单
     * @param memberOrderCreateCommand
     */
    void delPrePayOrder(MemberOrderCreateCommand memberOrderCreateCommand);

    /**
     * 获取C端用户预支付单的过期时间
     * @param memberOrderCreateCommand
     * @return
     */
    Long getPrePayOrderExpire(MemberOrderCreateCommand memberOrderCreateCommand);

    void deliverDelete(Long l);

    void updateOrderShip(String orderNo, ShipVO shipVo);

    List<OrderDTO> listDOByOrderStateAndUpdateTimeLessThan(OrderEnum.State orderState, LocalDateTime updateTime);

    /**
     * 交易单数量统计
     *
     * @param orderQuery 查询条件
     * @return 订单数量
     */
    Integer orderCount(OrderQuery orderQuery);

    /**
     * 按会员账号批量统计累计成交
     *
     * <p>成交口径: 会员订单且 pay_time 非空, 一单计一笔, 金额取会员实付 pay_amount, 不扣退款</p>
     *
     * @param memberIdList 会员账号ID列表
     * @return 会员累计成交统计列表, 无成交会员不返回
     */
    List<MemberDealStatDTO> memberDealStats(List<Long> memberIdList);

    /**
     * 会员删除订单
     *
     * <p>按交易单号 + 会员ID + 要求状态 置 show_del_flag=NO, 只影响会员端查询;
     * 条件更新带状态约束, 防止校验后订单状态变化仍被删除</p>
     *
     * @param orderNo       交易单号
     * @param memberId      会员账号ID
     * @param requiredState 允许删除的前置订单状态
     * @return 影响行数, 0 表示订单不存在、不属于该会员或状态不符
     */
    int memberDeleteOrder(String orderNo, Long memberId, OrderEnum.State requiredState);

    /**
     * 按交易单ID查物流列表
     *
     * @param orderNo 交易单ID(物流表列名 spu_order_id 存 orderId 值)
     * @return 物流列表
     */
    List<DeliverVO> deliverListByOrderNo(String orderNo);

    /**
     * 按主键查发货单
     *
     * @param id 发货单 ID (正数)
     * @return 发货单; 不存在返回 null
     */
    DeliverVO deliver(Long id);

    /**
     * 按物流单号前缀查交易单号 (测试环境加速订单流转用)
     *
     * <p>只匹配 deliver 表 express_no 前缀。调用方须先确认前缀非空且非生产环境,
     * 本方法不做环境判断。</p>
     *
     * @param prefix 物流单号前缀; 空则回空列表
     * @return 交易单号列表 (已去重); 无则空列表
     */
    List<String> deliverOrderNoListByExpressPrefix(String prefix);

    List<DeliverVO> deliverListByQuery(DeliverQuery deliverQuery);

    /**
     * 保存/更新订单状态记录
     */
    OrderStateRecordEntity createStateRecord(OrderStateRecordEntity record);

    Page<OrderStateRecordEntity> recordPage(OrderStateRecordQuery query);

    /**
     * 按交易单号查询订单状态记录列表(按操作时间正序, 不分页)
     *
     * @param orderNo 交易单号
     * @return 订单状态记录列表
     */
    List<OrderStateRecordEntity> recordListByOrderNo(String orderNo);

    List<String> orderNoList(OrderQuery orderQuery);

    /**
     * 按会员与铺货行集查已购 (支付过) 的铺货行
     *
     * <p>「是否买过」角标用; 支付过即算, 退款不回退标识; 待付款与已关闭 (未支付) 不算</p>
     *
     * @param memberId 会员账号ID
     * @param storeGoodsIdList 铺货 SPU 行 ID 集 (store_goods 主键)
     * @return 已购铺货行 ID 集 (入参子集, 去重), 无已购返回空集
     */
    Set<Long> purchasedStoreGoodsIds(Long memberId, List<Long> storeGoodsIdList);
}
