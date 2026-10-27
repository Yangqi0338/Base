package com.newzkl.platform.base.biz.order.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrderItem;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.OldColumnName;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 待结算订单 (原 settle_order_wait)
 *
 * <p>待结算队列: 粒度为「订单 × SPU × 供应商」—— 同一订单内不同 SPU 的账期起点可不同
 * (GOODS_AUDIT 按各 SPU 审核通过时间推周期), 故按 (supplierId, spuId) 拆行;
 * 一供应商一条正向行 (scene=0), 每次售后冲正一条反向行 (scene=1)。
 * 订单明细 (SKU/运费/冲正金额) 落 {@code settle_order_item}; 本表只保留行级状态、
 * 结算时间与汇总金额。</p>
 *
 * <p>{@code settleDate} 是"本行在哪一天结算", 由到期日经供应商账单周期
 * (MONTH_ONLY 每月N日 / GOODS_AUDIT 审核起每N日) 推算而来, 日级精度; job 按该日结算。
 * 容器自发货节点才建, 故本表不设撤销态。订单主键、下单与支付时间皆为建行时回填的快照,
 * 使结算明细查询不必再 join order。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class SettleOrderDO extends BaseDO {

    /**
     * 供应商ID
     */
    @Index
    private Long supplierId;
    /**
     * 交易单号
     */
    @Index
    private String orderNo;
    /**
     * 订单主键快照
     *
     * <p>建行时按交易单号从 {@code order} 回填, 供结算明细出参 spuOrderId 使用;
     * 以订单主键承载旧语义。仅读出参, 不参与查询。</p>
     */
    private Long orderId;
    /**
     * 下单时间快照
     *
     * <p>建行时从 {@code order.create_time} 回填, 出参 createOrderTime 直读本列, 免 join。</p>
     */
    private LocalDateTime createOrderTime;
    /**
     * 订单支付完成时间快照
     *
     * <p>建行时从 {@code order} 回填, 供账期推算与对账取数, 不参与查询。</p>
     */
    private LocalDateTime payTime;
    /**
     * 本行归属 SPU
     *
     * <p>settle_order 粒度为「订单 × SPU × 供应商」: 同一订单内不同 SPU 的账期起点可不同
     * (GOODS_AUDIT 按各 SPU 审核通过时间推周期), 故按 (supplierId, spuId) 拆行。
     * 存量旧行为空, 读取侧按订单级退化兼容。</p>
     */
    @Index
    private Long spuId;
    /**
     * SPU 审核通过时间快照
     *
     * <p>建行时经 {@code GoodsApi} 端口取本行 SPU 的审核通过时间落盘。GOODS_AUDIT 账期以此为该 SPU
     * 的账单周期起点, 使结算日推算不再跨 biz 查商品; 存量为空时推算回退 MONTH_ONLY。</p>
     */
    private LocalDateTime spuAuditPassTime;
    /**
     * 归属结算日
     *
     * <p>本行在哪一天结算。由「到期日」经供应商账单周期推算而来:
     * 到期日 = 收货即结取收货日 / 完成即结取完成日 / 完成后N天取完成日+N;
     * 再由 MONTH_ONLY (每月N日) 或 GOODS_AUDIT (审核起每N日) 推到首个不早于到期日的结算日。
     * 为空表示尚未到达条件节点 (不参与结算 job)。日级精度, 不含时分秒。</p>
     */
    @Index
    private LocalDate settleDate;
    /**
     * 结算场景
     *
     * @ext 0 正向待结算 / 1 售后反向
     */
    @Index
    private Integer settleScene;
    /**
     * 反向关联键
     *
     * <p>反向行=售后单ID; 正向行=0 (与 order_no + settle_scene 组成幂等唯一键)</p>
     */
    @Index
    private Long reverseRef;
    /**
     * 供应商结算类型快照
     *
     * <p>0 订单完成即结 / 1 收货即结 / 2 订单完成后N天 (取订单快照, 空则读供应商配置)</p>
     */
    private Integer settleType;
    /**
     * 最后驱动节点
     *
     * @ext 0 下单 / 1 支付 / 2 发货 / 3 收货 / 4 完成 / 5 取消 / 6 售后
     */
    private Integer triggerNode;
    /**
     * 是否已结算
     *
     * <p>二态: NO 未结算 / YES 已结算。容器自发货节点才建, 而取消订单只能在发货前操作,
     * 故本表无撤销态; 存量旧值 2 (原已撤销) 由回刷 SQL 置为逻辑删除。</p>
     */
    @Index
    @OldColumnName("settle_state")
    private CommonEnum.YesOrNo settled;
    /**
     * 结算时间
     *
     * <p>已结算时记录结算时刻</p>
     */
    private LocalDateTime settleTime;
    /**
     * 结算单ID
     *
     * <p>已结算后回填所属 settle_record</p>
     */
    @Index
    private Long settleRecordId;
    /**
     * 原结算单ID
     *
     * <p>仅反向行使用: 被冲正的原结算单, 结算时回填 reverse_of_record_id</p>
     */
    @Index
    private Long sourceSettleRecordId;
    /**
     * 售后单ID (反向行)
     */
    private Long refundId;
    /**
     * 售后状态
     *
     * <p>售后在途保护标记; job 结算时可据此跳过在途行 (当前保留列兼容)</p>
     */
    private RefundEnum.State refundState;
    /**
     * 货款金额合计
     */
    private Money goodsAmount;
    /**
     * 运费金额合计
     */
    private Money freightAmount;
    /**
     * 退款/冲正金额合计
     *
     * <p>正向行为 0; 反向行为冲正总额 (正数)</p>
     */
    private Money refundAmount;
    /**
     * 应结金额合计
     *
     * <p>= 货款 + 运费 − 退款/冲正 (分)</p>
     */
    private Money settleMoney;
    /**
     * 件数合计
     */
    private Integer skuCount;
    /**
     * 备注
     *
     * <p>撤销/作废原因</p>
     */
    private String remark;
    /**
     * 订单明细 (JSON 冗余)
     *
     * <p>商品/运费/冲正明细直接以 JSON 存本行, 不再单独建 settle_order_item 表;
     * 金额仍在对象内用 Money 字段承载, 仅落库方式为 JSON。</p>
     */
    @JsonSerializable
    private List<SettleOrderItem> settleOrderItem;
}
