package com.newzkl.platform.base.biz.order.domain.service;




import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.model.req.FreightSettleOrderWaitCommand;
import com.newzkl.platform.base.biz.order.model.req.ReverseSettleCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleGoodsCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleTypeListReq;
import com.newzkl.platform.base.biz.order.model.req.query.SettleGoodsQuery;
import com.newzkl.platform.base.biz.order.model.req.SettleOrderWaitCommand;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordItemQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.res.RevokeWaitSettleRes;
import com.newzkl.platform.base.biz.order.model.res.ReverseSettleRes;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.biz.order.model.vo.ExecuteSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundSettleStateVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleGoodsVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderWaitVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordItemVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
* 结算商品信息表
* @author fang
*/
public interface SettleDomain {
    /**
     * 结算商品信息表创建
     * @param settleGoodsCommand
     * @return
     */
    Long settleGoodsSave(SettleGoodsCommand settleGoodsCommand);
    /**
     * 执行结算
     * @param supplierId 供应商ID
     * @param settlementConfigRpcVO 结算配置
     * @param settleGoodsVOList 待结算商品
     * @param settleTime 结算时间
     * @return
     */
    ExecuteSettleRes executeSettle(Long supplierId, SettlementConfigVO settlementConfigRpcVO, List<SettleGoodsVO> settleGoodsVOList, LocalDateTime settleTime);

    /**
     * 执行结算
     * @param supplierId 供应商ID
     * @param settleOrderWaitVOList 待结算订单
     * @param settleTime 结算时间
     * @return
     */
    ExecuteSettleRes executeSettle2(Long supplierId, List<SettleOrderWaitVO> settleOrderWaitVOList, LocalDateTime settleTime);
    /**
     * 待结算订单记录创建
     * @param settleOrderWaitCommandList
     * @param settleType
     */
    void settleOrderWaitSave(List<SettleOrderWaitCommand> settleOrderWaitCommandList, EarningsEnum.SettleType settleType);
    /**
     * 结算商品信息表-值对象列表
     * @param settleGoodsQuery
     * @return
     */
    Page<SettleGoodsVO> settleGoodsVOList(SettleGoodsQuery settleGoodsQuery);
    /**
     * 待结算运费记录创建
     * @param asList
     */
    void freightSettleOrderWaitSave(List<FreightSettleOrderWaitCommand> asList, EarningsEnum.SettleType settleOrderType);

    /**
     * 结算单分页
     * @param settleRecordQuery 结算单查询
     * @return 结算单值对象分页
     */
    Page<SettleRecordVO> settleRecordVOList(SettleRecordQuery settleRecordQuery);

    /**
     * 结算单详情分页
     * @param settleRecordItemQuery 结算单详情查询
     * @return 结算单详情值对象分页
     */
    Page<SettleRecordItemVO> settleRecordItemPage(SettleRecordItemQuery settleRecordItemQuery);

    /**
     * 结算类型明细
     * @param settleTypeList 结算类型查询
     * @return 结算类型明细列表
     */
    List<SettleOrderWaitVO> settleTypeList(SettleTypeListReq settleTypeList);

    /**
     * 结算单值对象
     * @param settleRecordId 结算单ID
     * @return 结算单值对象
     */
    SettleRecordVO settleRecordVO(Long settleRecordId);

    /**
     * 创建反向结算单待结算行 (售后冲正)
     *
     * <p>售后通过且该 SKU 已出结算单时调用: 落一条 {@code type=2} 的待结算行, 冲正金额取正数
     * (按已签口径 = 采购价 × 退款数量), {@code settle_time_node} 取次日 0 点毫秒时间戳,
     * 由每日结算 job 捞取后生成反向结算单 (金额取负, 回填 {@code reverse_of_record_id})。
     * 幂等键 = {@code refundId + skuId}: 同一售后单同一 SKU 重复调用返回已存在行, 不重复落库。</p>
     *
     * @param command 反向结算创建入参 (交易单号 / 供应商 / SPU / SKU / 售后单 / 冲正金额必填)
     * @return 反向待结算行 ID 与生效时间节点
     */
    ReverseSettleRes createReverseSettle(ReverseSettleCommand command);

    /**
     * 查询退款时点该订单/SKU 的结算状态
     *
     * <p>三态: 无结算单 ({@code NONE}) / 待结算 ({@code WAIT_SETTLE}, 存在 settle_state=0 正向行) /
     * 已结算 ({@code SETTLED}, 存在 settle_state=1 且已挂结算单的正向行)。已结算时回传原结算单 ID,
     * 供调用方生成反向结算单时作为 {@code sourceSettleRecordId}。</p>
     *
     * @param orderNo 交易单号
     * @param skuId   SKU ID
     * @return 结算状态; 无任何待结算/结算记录时返回 {@code NONE} 且各 ID 为 null
     */
    RefundSettleStateVO queryRefundSettleState(String orderNo, Long skuId);

    /**
     * 撤销待结算 (售后通过且尚未生成结算单)
     *
     * <p>逻辑删除该订单该 SKU 的未结算正向待结算行 (type=0/1, settle_state=0), 幂等:
     * 重复调用撤销行数为 0。若已存在结算单则不再删除, 返回 {@code hasSettleRecord=true} 且
     * {@code needReverseSettle=true}, 提示调用方改走反向结算单。</p>
     *
     * <p>已打款判定依赖 {@code settle_record.pay_state}, 该字段待 task 09 落地, 当前恒按
     * "未知/未打款" 处理并在返回中标注, 见 {@link RevokeWaitSettleRes#isPaid()}。</p>
     *
     * @param orderNo 交易单号
     * @param skuId   SKU ID
     * @return 撤销行数与结算单信号
     */
    RevokeWaitSettleRes revokeWaitSettle(String orderNo, Long skuId);

}
