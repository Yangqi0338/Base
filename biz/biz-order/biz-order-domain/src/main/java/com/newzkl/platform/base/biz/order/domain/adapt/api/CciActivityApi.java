package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckQuery;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckRes;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityBindDTO;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityDTO;

import java.util.List;

/**
 * CCI 分销活动出站端口
 *
 * <p>下单链路需要校验活动可用性并拍快照、绑定活动订单关联数据、守卫读取消后限制时经本端口取数:
 * 活动归属市场域(插件 plugin-activity), 由基础设施层实现端口并转调市场域 facade;
 * 插件缺席时各方法静默降级 (校验→不可用/发放→0/绑定→no-op/读取→空集)</p>
 */
public interface CciActivityApi {

    /**
     * 校验活动并返回下单快照
     *
     * @param query 活动ID + 待校验商品铺货行 ID 集 (store_goods 主键)
     * @return 校验结果(活动不存在或不可用时 usable=false); 永不为 null
     */
    CciActivityCheckRes checkAndSnapshot(CciActivityCheckQuery query);

    /**
     * 支付完成同步发放 CCI 分佣
     *
     * <p>临时联调: 组合支付链路无三方回调且 MQ 消费未运行时分佣不落库, 支付完成处当场同步发放;
     * 与支付完成事件消费者同一发放口径, 幂等 (重复发放按已有记录跳过)</p>
     *
     * @param orderId 订单主键
     * @return 本次发放涉及的分佣记录数 (含跳过), 无奖励/活动缺失返回 0
     */
    int grantCommissions(Long orderId);

    /**
     * 绑定订单活动关联数据
     *
     * <p>订单落库后同事务内调用 (携活动快照); 组合支付扣款成功后仅携 cciPayAmount 回补实扣;
     * 幂等——同订单已存在不重复插入; 插件缺席时 no-op</p>
     *
     * @param dto 绑定数据
     */
    void bindOrderActivity(CciOrderActivityBindDTO dto);

    /**
     * 按订单 ID 集查询活动关联数据
     *
     * <p>守卫 (取消/售后) 与分佣读源: 原订单表快照列迁出活动订单关联表后的读取通道;
     * 无关联记录的订单不返回; 插件缺席时返回空集</p>
     *
     * @param orderIds 订单主键集, 空集合返回空集
     * @return 关联数据列表, 永不为 null
     */
    List<CciOrderActivityDTO> listOrderActivity(List<Long> orderIds);
}
