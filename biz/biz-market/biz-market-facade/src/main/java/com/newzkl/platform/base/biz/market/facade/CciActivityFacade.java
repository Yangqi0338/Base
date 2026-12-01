package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityBindRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcVO;

import java.util.List;

/**
 * CCI 分销活动对外契约
 *
 * <p>供订单等服务域下单时校验活动可用性并取活动摘要快照 (售后/取消限制、活动内有效商品集)</p>
 *
 * @author noah
 */
public interface CciActivityFacade {

    /**
     * 下单校验并取活动快照
     *
     * <p>活动不存在或当前不可用时 usable=false, 其余字段为空, 不抛异常;
     * validGoodsIds 为入参铺货行 (store_goods 主键) 与活动有效商品集的交集, 订单侧据其判断商品是否全在活动内</p>
     *
     * @param query 下单校验入参 (活动ID + 订单商品铺货行 ID 集)
     * @return 活动快照
     */
    CciActivitySnapshotRpcVO checkAndSnapshot(CciOrderCheckRpcQuery query);

    /**
     * 查活动商品展示奖励金额
     *
     * <p>商品详情等单商品展示场景取 CCI 与佣金角标, 计算口径与活动专区商品卡一致;
     * 活动不可用/商品不在活动有效商品集内/无第一代奖励配置时 usable=false, 金额为空, 不抛异常</p>
     *
     * @param query 奖励查询入参 (活动ID + 商品 SPU ID + 销售价)
     * @return 奖励金额
     */
    CciSelfAwardRpcVO selfAward(CciSelfAwardRpcQuery query);

    /**
     * 绑定订单活动关联数据
     *
     * <p>订单落库后由订单侧同事务内调用, 把活动相关数据 (结算节点/售后限制/CCI 实扣金额) 外置到活动订单关联表;
     * 同 orderId 已存在记录时幂等不重复插入, 入参 cciPayAmount 非空时补齐更新 (组合支付扣款回补实扣), 不抛异常</p>
     *
     * @param req 绑定入参
     */
    void bindOrderActivity(CciOrderActivityBindRpcReq req);

    /**
     * 按订单 ID 集查询活动关联数据
     *
     * <p>订单守卫 (取消/售后) 与分佣记录读源; 按 orderId 去重映射, 无关联记录的订单不返回 (空集), 不抛异常</p>
     *
     * @param query 查询入参
     * @return 关联数据集
     */
    List<CciOrderActivityRpcVO> listOrderActivity(CciOrderActivityRpcQuery query);
}
