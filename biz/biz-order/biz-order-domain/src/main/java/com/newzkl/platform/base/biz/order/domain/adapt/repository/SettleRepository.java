package com.newzkl.platform.base.biz.order.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrderItem;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordItemDTO;
import com.newzkl.platform.base.biz.order.model.req.SettleTypeListReq;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordItemQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderWaitVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 结算仓储 (9402 重构后: 结算单 + 待结算订单两支)
 *
 * @author KC
 */
public interface SettleRepository {

    // ==================== settle_record 结算单 ====================

    /**
     * 结算单值对象
     *
     * @param settleRecordId 结算单ID
     * @return 结算单; 无则 null
     */
    SettleRecordVO settleRecordVO(Long settleRecordId);

    /**
     * 按供应商 + 归属日期 + 类型查结算单 (一天一供应商一单)
     *
     * @param supplierId 供应商ID
     * @param settleDate 归属结算日
     * @param recordType 结算单类型 (0 正常 / 1 反向)
     * @return 结算单; 无则 null
     */
    SettleRecordDTO settleRecordBySupplierAndDate(Long supplierId, LocalDate settleDate, SettleEnum.RecordType recordType);

    /**
     * 按归属日期 + 类型查全部结算单 (job 结算昨日用)
     *
     * @param settleDate 归属结算日
     * @param recordType 结算单类型
     * @return 结算单列表, 无则空列表
     */
    List<SettleRecordDTO> settleRecordListByDate(LocalDate settleDate, SettleEnum.RecordType recordType);

    /**
     * 结算单分页
     *
     * @param query 查询条件
     * @return 结算单分页
     */
    Page<SettleRecordVO> settleRecordVOList(SettleRecordQuery query);

    /**
     * 结算单明细分页
     *
     * @param query 查询条件
     * @return 明细分页
     */
    Page<SettleRecordItemDTO> settleRecordItemPage(SettleRecordItemQuery query);

    /**
     * 标记结算单已结算 (CAS: 仅未结算单可改)
     *
     * <p>命中 0 行说明并发下已被他人结算, 调用方据此不得重复打款与重复发结算完成消息。</p>
     *
     * @param settleRecordId 结算单ID
     * @return 影响行数
     */
    int settleRecordMarkSettled(Long settleRecordId);

    /**
     * 新增结算单
     *
     * @param settleRecord 结算单
     */
    void settleRecordSave(SettleRecordDTO settleRecord);

    /**
     * 更新结算单 (按主键)
     *
     * @param settleRecord 结算单
     */
    void settleRecordEdit(SettleRecordDTO settleRecord);

    /**
     * 删除结算单下全部明细 (重构前先清空再重建)
     *
     * @param settleRecordId 结算单ID
     */
    void settleRecordItemDeleteByRecordId(Long settleRecordId);

    /**
     * 批量保存结算单明细
     *
     * @param settleRecordItemList 明细列表
     */
    void settleRecordItemSaveBatch(List<SettleRecordItemDTO> settleRecordItemList);

    // ==================== settle_order 待结算订单 ====================

    /**
     * 按订单 + 场景 + 反向键查待结算订单 (幂等 upsert 查重)
     *
     * @param orderNo     交易单号
     * @param settleScene 结算场景
     * @param reverseRef  反向关联键
     * @return 待结算订单; 无则 null
     */
    /**
     * 按「订单 × 供应商 × SPU × 场景 × 反向键」定位待结算订单行
     *
     * <p>settle_order 粒度为订单 × SPU × 供应商, 故定位须带齐这三维。
     * 存量旧行无 spu_id: 精确匹配不到时回退查该订单该供应商的 spu_id 为空行并复用,
     * 以免新旧双模期间对同一 SPU 重复建行。</p>
     *
     * @param orderNo     交易单号
     * @param supplierId  供应商ID
     * @param spuId       SPU ID
     * @param settleScene 结算场景
     * @param reverseRef  反向关联键 (正向传 0)
     * @return 待结算订单行; 无则 null
     */
    SettleOrder settleOrderBySupplierSpu(String orderNo, Long supplierId, Long spuId, Integer settleScene, Long reverseRef);

    /**
     * 按条件查待结算订单
     *
     * @param query 查询条件
     * @return 待结算订单列表
     */
    List<SettleOrder> settleOrderList(SettleOrderQuery query);

    /**
     * 按供应商 + 归属日期 + 场景查待结算订单
     *
     * @param supplierId  供应商ID
     * @param settleDate  归属结算日
     * @param settleScene 结算场景
     * @return 待结算订单列表
     */
    List<SettleOrder> settleOrderListBySupplierDate(Long supplierId, LocalDate settleDate, Integer settleScene);

    /**
     * 按交易单号查全部待结算订单 (正向 + 反向)
     *
     * @param orderNo 交易单号
     * @return 待结算订单列表
     */
    List<SettleOrder> settleOrderListByOrderNo(String orderNo);

    /**
     * 保存/更新待结算订单
     *
     * @param settleOrder 待结算订单
     * @return 主键
     */
    Long settleOrderSave(SettleOrder settleOrder);

    /**
     * 回填待结算订单归属日期、结算类型与驱动节点
     *
     * @param settleOrderId 待结算订单ID
     * @param settleDate    归属结算日
     * @param settleType    结算类型快照
     * @param triggerNode   驱动节点
     * @return 影响行数
     */
    int settleOrderEditSettleDate(Long settleOrderId, LocalDate settleDate, Integer settleType, Integer triggerNode);

    /**
     * 批量更新待结算订单结算状态 (CAS: 仅 state=0 可改)
     *
     * @param settleOrderIdList 待结算订单ID集合
     * @param settleState       目标状态
     * @param settleRecordId    结算单ID
     * @param settleTime        结算时间
     * @return 影响行数
     */
    /**
     * 批量标记待结算订单行已结算 (CAS: 仅未结算行可改)
     *
     * <p>状态为二态, 故不再传目标状态; CAS 命中 0 行说明并发下已被他人结算。</p>
     *
     * @param settleOrderIdList 待结算订单行ID集合
     * @param settleRecordId    结算单ID
     * @param settleTime        结算时刻
     * @return 影响行数
     */
    int settleOrderMarkSettled(List<Long> settleOrderIdList, Long settleRecordId, LocalDateTime settleTime);

    /**
     * 回填待结算订单所属结算单ID (未结算但已 append 到当日结算单时)
     *
     * @param settleOrderIdList 待结算订单ID集合
     * @param settleRecordId    结算单ID
     * @return 影响行数
     */
    int settleOrderEditRecordId(List<Long> settleOrderIdList, Long settleRecordId);

    /**
     * 批量保存待结算订单明细
     *
     * @param settleOrderItemList 明细列表
     */
    void settleOrderItemSaveBatch(List<SettleOrderItem> settleOrderItemList);

    /**
     * 查待结算订单明细
     *
     * @param settleOrderId 待结算订单ID
     * @return 明细列表
     */
    List<SettleOrderItem> settleOrderItemList(Long settleOrderId);

    /**
     * 按交易单号 + SKU 查明细 (售后阶段判定)
     *
     * @param orderNo 交易单号
     * @param skuId   SKU ID
     * @return 明细列表
     */
    List<SettleOrderItem> settleOrderItemListByOrderSku(String orderNo, Long skuId);

    /**
     * 结算类型明细 (按结算单 + 明细类型取结算订单行)
     *
     * <p>不新增 DAO 查询: 复用 {@link #settleOrderList(SettleOrderQuery)}, 通过
     * {@link SettleOrderQuery#getSettleRecordId()} 按结算单归集, 再展开行内 JSON 明细过滤类型。
     * 数据全部来自快照, 读路径不 join order / sku_order。</p>
     *
     * @param req 结算单ID + 明细类型 (0 商品 / 1 运费 / 2 售后冲正)
     * @return 结算订单行列表, 无则空列表
     */
    List<SettleOrderWaitVO> settleTypeList(SettleTypeListReq req);

    /**
     * 删除待结算订单下指定 SKU 的明细 (售后未结算撤销)
     *
     * @param settleOrderId 待结算订单ID
     * @param skuId         SKU ID
     * @return 影响行数
     */
    int settleOrderItemDeleteBySku(Long settleOrderId, Long skuId);

    /**
     * 按来源删除待结算订单明细 (节点重放时先删后建, 保证幂等)
     *
     * @param settleOrderId 待结算订单ID
     * @param itemSource    明细来源 (0 商品 / 1 运费 / 2 售后冲正)
     * @param refundId      售后单ID (冲正行; 非冲正传 null)
     * @param skuId         SKU ID; 传入时只删该 SKU 的行, 为 null 时不限定 SKU。
     *                      同一售后单含同 SPU 多个 SKU 时必须传, 否则后一 SKU 会删掉前一 SKU 的明细
     * @return 影响行数
     */
    int settleOrderItemDeleteBySource(Long settleOrderId, Integer itemSource, Long refundId, Long skuId);

    /**
     * 查询供应商完整结算配置
     *
     * @param supplierId 供应商ID
     * @return 结算配置; 无则 null
     */
    SettlementConfigVO querySupplierSettlementConfig(Long supplierId);
}
