package com.newzkl.platform.base.biz.order.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.req.ReverseSettleCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleOrderNodeCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleTypeListReq;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordItemQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.res.RevokeWaitSettleRes;
import com.newzkl.platform.base.biz.order.model.res.ReverseSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.ExecuteSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundSettleStateVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderItemVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderWaitVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordItemVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordVO;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;

import java.time.LocalDate;
import java.util.List;

/**
 * 结算领域服务 (9402: settle_order/item + 日结算单)
 *
 * <p>职责: 订单节点落待结算订单与明细、按归属日期追加/重构结算单 (appendSettlement)、
 * 结算昨日单、反向结算与售后阶段判定。结算单口径只含货款/运费/退款 (无服务费/优惠)。</p>
 *
 * @author KC
 */
public interface SettleDomain {

    /**
     * 订单节点落库
     *
     * <p>每个订单节点调用: ① upsert {@code settle_order}(+{@code settle_order_item});
     * ② 按归属日期查结算单, 存在则 appendSettlement 重构金额与明细。重复调用幂等。</p>
     *
     * @param command 节点入参
     * @return 待结算订单ID; 取消节点或无单时返回对应ID/null
     */
    Long saveSettleOrderOnNode(SettleOrderNodeCommand command);

    /**
     * 追加/重构结算单 (appendSettlement)
     *
     * <p>按待结算订单的归属日期定位 (供应商, 日期, 类型) 结算单 (无则创建空单),
     * 用该日期下全部未撤销待结算订单及其明细重算单头金额与"类型×SPU"明细。</p>
     *
     * @param settleOrder 待结算订单 (须带 supplierId/settleDate/settleScene)
     */
    void appendSettlement(SettleOrder settleOrder);

    /**
     * 创建空结算单 (job ②: 今天有 settle_order 数据则建当天空单)
     *
     * @param supplierId 供应商ID
     * @param settleDate 归属结算日
     * @param recordType 结算单类型 (0 正常 / 1 反向)
     * @return 已存在或新建的结算单
     */
    SettleRecordVO createEmptySettleRecord(Long supplierId, LocalDate settleDate, SettleEnum.RecordType recordType);

    /**
     * 结算指定结算单 (job ①: 结算"昨天"的结算单)
     *
     * <p>重构单头/明细 → 待结算订单置已结算并回填单号 → 发布结算事件。
     * 打款由应用层 (job) 在本方法事务提交后执行。</p>
     *
     * @param settleRecordId 结算单ID
     * @return 结算单号与应结金额
     */
    ExecuteSettleRes settleSettleRecord(Long settleRecordId);

    /**
     * 结算单分页
     *
     * @param settleRecordQuery 查询条件
     * @return 分页
     */
    Page<SettleRecordVO> settleRecordVOList(SettleRecordQuery settleRecordQuery);

    /**
     * 结算单明细分页
     *
     * @param settleRecordItemQuery 查询条件
     * @return 分页
     */
    Page<SettleRecordItemVO> settleRecordItemPage(SettleRecordItemQuery settleRecordItemQuery);

    /**
     * 结算单值对象
     *
     * @param settleRecordId 结算单ID
     * @return 结算单; 无则 null
     */
    SettleRecordVO settleRecordVO(Long settleRecordId);

    /**
     * 待结算订单明细
     *
     * @param settleOrderId 待结算订单ID
     * @return 明细列表
     */
    List<SettleOrderItemVO> settleOrderItemList(Long settleOrderId);

    /**
     * 结算类型明细
     *
     * @param settleTypeListReq 结算单ID + 明细类型 (0 商品 / 1 运费 / 2 售后冲正)
     * @return 结算订单行列表, 无则空列表
     */
    List<SettleOrderWaitVO> settleTypeList(SettleTypeListReq settleTypeListReq);

    /**
     * 撤销未结算待结算订单 (取消订单)
     *
     * @param orderNo 交易单号
     * @param remark  撤销原因
     * @return 撤销条数
     */
    int revokeSettleOrder(String orderNo, String remark);

    /**
     * 创建反向结算单待结算订单 (售后冲正, 次日生效)
     *
     * <p>幂等键 = {@code orderNo + refundId}。写入 {@code settle_order}(scene=1) + item(source=2),
     * 并立即 append 到次日结算单。</p>
     *
     * @param command 反向结算入参
     * @return 反向待结算订单ID与生效日期
     */
    ReverseSettleRes createReverseSettle(ReverseSettleCommand command);

    /**
     * 查询退款时点该订单/SKU 的结算状态
     *
     * @param orderNo 交易单号
     * @param skuId   SKU ID
     * @return 三态: 无结算单 / 待结算 / 已结算 (含原结算单ID)
     */
    RefundSettleStateVO queryRefundSettleState(String orderNo, Long skuId);

    /**
     * 撤销待结算 (售后通过且尚未结算)
     *
     * <p>删除该订单该 SKU 的待结算明细并重构其结算单; 若已结算则返回需生成反向单信号。</p>
     *
     * @param orderNo 交易单号
     * @param skuId   SKU ID
     * @return 撤销条数与结算单信号
     */
    RevokeWaitSettleRes revokeWaitSettle(String orderNo, Long skuId);

    /**
     * 判定运费是否已结算
     *
     * <p>查询 settle_order 表是否存在该单 source=1(运费) 的结算记录,
     * 用于避免发货节点重复触发运费结算。</p>
     *
     * @param orderNo 交易单号
     * @return true=已结算; false=未结算
     */
    boolean hasFreightSettled(String orderNo);
}
