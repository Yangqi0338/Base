package com.newzkl.platform.base.biz.order.domain.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.OrderStateRecordEntity;
import com.newzkl.platform.base.biz.order.model.req.*;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderStateRecordQuery;
import com.newzkl.platform.base.biz.order.model.res.*;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.logistics.LogisticsTrack;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @author KC
 *  订单
 * @date
 */
public interface OrderDomain {

    /**
     * 创建订单聚合
     *
     * <p>首次正式落库前采集商品标签快照, 后续保存不再重新采集</p>
     *
     * @param orderRes 待创建订单聚合
     */
    void orderAggCreate(OrderRes orderRes);

    /**
     * 订单聚合保存
     *
     * <p>仅保存, 不采集标签; 首次创建必须走 {@link #orderAggCreate(OrderRes)}</p>
     *
     * @param orderRes 订单聚合
     */
    void orderAggSave(OrderRes orderRes);
    /**
     * 派发订单
     * @param orderNoList
     */
    void sendOrder(List<String> orderNoList);

    /**
     * 发货SKU
     * @param deliverCommand
     * @return
     */
    DeliverRes deliverCreate(DeliverCommand deliverCommand);
    /**
     * 收货SKU订单
     * @param orderNo 交易单ID
     * @param skuOrderNoList
     * @return
     */
    ReceiveSkuOrderRes receiveSkuOrder(String orderNo, List<String> skuOrderNoList);
    /**
     * 完成SKU订单
     * @param orderNo 交易单ID
     * @param skuOrderNoList
     * @return
     */
    CompleteSkuOrderRes completeSkuOrder(String orderNo, List<String> skuOrderNoList);
    /**
     * 消费者取消交易单
     *
     * @param orderNo 交易单ID
     * @param cancelReason
     */
    void cancelOrder(String orderNo, String cancelReason);

    /**
     * 渠道取消交易单
     *
     * @param orderNo 交易单ID
     * @param cancelReason
     */
    void channelCancelOrder(String orderNo, String cancelReason);

    /**
     * 会员删除订单
     *
     * <p>仅已完成(SUCCESS)订单允许删除; 其余状态(含待支付)拒绝, 待支付应走取消。
     * 删除仅置 show_del_flag=NO 隐藏会员端展示, 不删数据、不改订单状态;
     * 订单不存在或不属于当前会员时抛未找到, 不区分两种情形</p>
     *
     * @param orderNo 交易单号
     */
    void memberDeleteOrder(String orderNo);

    /**
     * 订单状态巡检变更
     *
     
     *
     * @param orderNoList 交易单ID列表, 可为 null
     * @param skuOrderNoList SKU订单ID列表, 可为 null
     * @return 状态变更结果
     */
    TripOrderChangeRes tripOrderChange(List<String> orderNoList, List<String> skuOrderNoList);

    /**
     * 三方回调关闭订单
     *
     * @param orderNo 交易单号
     * @return true=已关闭或幂等, false=不可关闭
     */
    boolean thirdPartyCloseOrder(String orderNo);

    /**
     * 退款通过后的订单状态同步
     *
     * <p>统一入口: 列表查交易单与 SKU 行 → SKU 行按退款结果置态(全退 CLOSE, 部分退保持,
     * 退款计数由原子更新完成) → 主单取 min(SKU 状态) 收敛 → 投 order:state 与逐行
     * order:sku:state</p>
     *
     * <p>计数按本售后单各 SKU 数量移位, 同 SKU 并行的其它部分售后不受影响</p>
     *
     * @param orderNo     交易单号
     * @param refundItems 本次售后单明细(SKU 订单号 + 退款数量)
     */
    void orderRefundUpdateState(String orderNo, List<RefundItemVO> refundItems);

    /**
     * 获取C端用户预支付单
     * @param memberOrderCreateCommand
     *
     * @return
     */
    OrderCreateRes getPrePayOrder(MemberOrderCreateCommand memberOrderCreateCommand);

    void deliverEdit(DeliverCodeCommand deliverCommand);

    /**
     * 订单收货地址修改 - 核心校验（整合所有前置校验逻辑，返回运费校验结果）
     *
     * @param orderRes 订单聚合对象
     * @param shipVO
     * @return 各SPU对应的最新运费（用于对比是否变动）
     */
    Map<Long, Money> validateOrderShipChange(OrderRes orderRes, ShipVO shipVO);

    /**
     * 校验运费是否变动（独立封装，便于两处调用）
     *
     
     *
     * @param orderRes 订单聚合
     * @param goodsFreight 最新运费信息
     */
    void validateFreightUnchanged(OrderRes orderRes, Map<Long, Money> goodsFreight);

    /**
     * 数据库层修改订单收货地址（最终执行更新）
     * @param orderNo 订单ID
     * @param shipVOJson 收货地址JSON串
     */
    void updateOrderShipDb(String orderNo, ShipVO shipVOJson);


    /**
     * 修改订单收货信息
     * @param command
     * @return
     */
    Boolean changeOrderShip(OrderShipCommand command);

    /**
     * 查询并组装单笔订单聚合视图。
     *
     * @param orderNo 交易单号
     * @return 订单聚合视图
     */
    OrderRes orderAggVO(String orderNo);

    /**
     * 查询并组装单笔订单聚合视图。
     *
     * @param query 交易单号
     * @return 订单聚合视图
     */
    OrderRes orderAggVO(OrderQuery query);

    /**
     * 分页查询并组装订单聚合视图。
     *
     * @param query 订单查询条件
     * @return 订单聚合分页
     */
    Page<OrderRes> orderAggVOList(OrderQuery query);

    /**
     * 交易单-列表
     * @param orderQuery
     * @return
     */
    Page<OrderVO> orderPage(OrderQuery orderQuery);

    /**
     * 批量修改订单状态
     *
     * <p>主单与 sku 单均按源状态条件更新; 返回值仅计主单, 调用方据此判断是否真正流转</p>
     *
     * @param orderNoList 交易单号列表
     * @param sourceState 源状态
     * @param toState     目标状态
     * @param orderExt    订单拓展信息, 可为 null
     * @return 实际流转的主单数, 处于非源状态的订单不计入
     */
    int batchUpdateOrderState(List<String> orderNoList, OrderEnum.State sourceState, OrderEnum.State toState, OrderExt orderExt);

    List<OrderDTO> listDOByOrderStateAndUpdateTimeLessThan(OrderEnum.State orderState, LocalDateTime updateTime);

    void orderEdit(OrderDTO orderEdit);

    /**
     * 回填订单分佣总额
     *
     * <p>分佣发放完成后按交易单号回填 commissionBalanceTotal / commissionCciTotal 冗余列,
     * 幂等可重复覆盖; 订单不存在时静默返回</p>
     *
     * @param orderNo      交易单号
     * @param balanceTotal 分佣余额总额
     * @param cciTotal     分佣 CCI 总额
     */
    void orderCommissionRecord(String orderNo, Money balanceTotal, Money cciTotal);

    /**
     * 交易单发货信息
     * @param orderNo 交易单ID
     * @return
     */
    Map<Long, List<DeliverVO>> orderDeliverInfo(String orderNo);

    /**
     * 订单物流轨迹
     *
     * <p>一个发货单 = 一个包裹 = 一条轨迹, 拆单发货的订单返回多条。
     * 单个包裹查询失败不影响其余包裹, 降级为无节点轨迹</p>
     *
     * @param orderNo 订单号
     * @return 轨迹列表, 无发货记录返回空集合
     */
    List<LogisticsTrack> orderTrack(String orderNo);

    /**
     * 扫描物流签收发货单并投递签收事件
     *
     * <p>定时任务入口: 取未标记签收且有运单号的发货单, 逐条查快递轨迹,
     * 已签收(signed==true)的投递物流签收事件并 CAS 回写标记, 未签收跳过;
     * 单条查询或处理失败只记日志不中断整批</p>
     *
     * @return 本次投递签收事件的包裹条数
     */
    int scanLogisticsSigned();

    /**
     * 新增订单状态记录（含领域规则校验）
     * @param entity 订单状态记录领域模型
     * @return 新增后的领域模型
     */
    OrderStateRecordEntity createStateRecord(OrderStateRecordEntity entity);

    Page<OrderStateRecordVO> recordPage(OrderStateRecordQuery query);

    /**
     * 按交易单号查询订单状态记录列表(按操作时间正序, 不分页)
     *
     * @param orderNo 交易单号
     * @return 订单状态记录列表
     */
    List<OrderStateRecordVO> recordListByOrderNo(String orderNo);

    /**
     * 创建订单
     * @param data
     * @param orderCreateCommand
     * @return
     */
    OrderCreateRes createOrder(OrderGoodsCheckV2Res data, OrderCreateCommand orderCreateCommand);

    /**
     * 保存预支付单
     * @param order
     * @param memberOrderCreateCommand
     */
    void savePrePayOrder(OrderCreateRes order, MemberOrderCreateCommand memberOrderCreateCommand);
}
