package com.newzkl.platform.base.biz.order.domain.adapt.repository;



import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.model.dto.SettleGoods;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrderWait;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordItemDTO;
import com.newzkl.platform.base.biz.order.model.req.*;
import com.newzkl.platform.base.biz.order.model.req.query.SettleGoodsQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderWaitQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordItemQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;

import java.time.LocalDateTime;
import java.util.List;

/**
* 结算商品信息表
* @author fang
*/
public interface SettleRepository {
    /**
     * 结算记录表-值对象
     * @param settleRecordId
     * @return
     */
    SettleRecordVO settleRecordVO(Long settleRecordId);
    /**
     * 结算记录表-值对象列表
     * @param settleRecordQuery
     * @return
     */
    Page<SettleRecordVO> settleRecordVOList(SettleRecordQuery settleRecordQuery);

    List<SettleOrderWaitVO> queryWaitSettleOrderTimeNode(Long settleTimeNode);

    /**
     * 查询商品待结算
     * @param spuIds
     * @return
     */
    List<SettleOrderWaitVO> queryWaitSettleOrder(List<Long> spuIds);
    /**
     * 结算商品信息表-创建
     * @param settleGoods
     * @return
     */
    Long settleGoodsSave(SettleGoods settleGoods);

    /**
     * 结算商品信息表-值对象列表
     * @param settleGoodsQuery
     * @return
     */
    Page<SettleGoodsVO> settleGoodsVOList(SettleGoodsQuery settleGoodsQuery);

    /**
     * 结算商品表修改 for 执行结算
     * @param supplierId 供应商ID
     * @param spuId spuId
     * @param settleMoney 结算金额
     * @param settleSkuCount 结算商品数量
     * @param nextSettlementTime 下次结算时间
     */
    boolean settleGoodsEditForExecuteSettle(Long supplierId, Long spuId, Money settleMoney, Integer settleSkuCount, LocalDateTime nextSettlementTime);
    /**
     * 结算商品表修改 for 执行空结算
     * @param supplierId 供应商ID
     * @param spuId spuId
     * @param nextSettlementTime 下次结算时间
     */
    boolean settleGoodsEditForExecuteEmptySettle(Long supplierId, Long spuId, LocalDateTime nextSettlementTime);
    /**
     * 待结算订单修改 for 执行结算
     * @param settleOrderWaitIdList 待结算订单ID
     * @param settleState 结算状态
     * @param settleTime 结算时间
     * @param settleRecordId 结算记录ID
     */
    int settleOrderWaitEditForExecuteSettle(List<Long> settleOrderWaitIdList, CommonEnum.YesOrNo settleState, LocalDateTime settleTime, Long settleRecordId);
    /**
     * 结算记录聚合保存
     * @param settleRecord
     */
    void settleRecordSave(SettleRecordDTO settleRecord);

    void settleRecordItemSaveBatch(List<SettleRecordItemDTO> settleRecordItemList);

    /**
     * 待结算订单信息表-批量创建
     * @param settleOrderWaitList
     */
    void settleOrderWaitSaveBatch(List<SettleOrderWait> settleOrderWaitList);

    /**
     * 更新待结算运费时间节点
     *
     * @param orderNo 交易单号
     * @param settleNodeTime 结算时间节点
     */
    void alterWaitSettleFreightTimeNode(String orderNo, Long settleNodeTime);

    Page<SettleRecordItemDTO> settleRecordItemPage(SettleRecordItemQuery settleRecordItemQuery);

    List<SettleOrderWaitVO> settleTypeList(SettleTypeListReq settleTypeList);

    /**
     * 查询供应商结算延迟天数(periodSetConfig.orderTypeDay), 用于结算类型2的N天后结算
     *
     * @param supplierId 供应商ID
     * @return 延迟天数
     */
    Integer querySupplierSettleConfig(Long supplierId);

    /**
     * 按条件查询待结算订单
     *
     * <p>供售后阶段判定 (按 orderNo + skuId) 与反向结算单幂等查重 (按 refundId + skuId + type=2) 使用。</p>
     *
     * @param query 查询条件
     * @return 待结算订单值对象列表, 无匹配返回空列表
     */
    List<SettleOrderWaitVO> querySettleOrderWait(SettleOrderWaitQuery query);

    /**
     * 撤销 (逻辑删除) 待结算订单
     *
     * <p>仅删除 still 未结算 (settle_state=0) 且类型在 {@code typeList} 内的行, 幂等:
     * 行已被删除或已结算时影响行数为 0。已结算行不允许撤销, 应走反向结算单。</p>
     *
     * @param settleOrderWaitIdList 待结算订单ID集合
     * @param typeList              允许撤销的结算类型集合 (0 商品 / 1 运费)
     * @return 实际撤销行数
     */
    int revokeWaitSettleOrder(List<Long> settleOrderWaitIdList, List<Integer> typeList);
}
