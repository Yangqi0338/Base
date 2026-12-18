package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckQuery;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckRes;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityDTO;

import java.util.List;

/**
 * CCI 分销活动出站端口
 *
 * <p>下单链路需要校验活动可用性并拍快照、守卫读取消后限制时经本端口取数:
 * 活动归属市场域(插件 plugin-activity), 由基础设施层实现端口并转调市场域 facade;
 * 关联绑定与分佣发放不在此端口——归支付成功事件 (GOODS_ORDER_PAY_SUCCESS) 经插件 MQ 消费者处理;
 * 插件缺席时各方法静默降级 (校验→不可用/读取→空集)</p>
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
