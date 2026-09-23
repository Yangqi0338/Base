package com.newzkl.platform.base.common.ddd.facade;


import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author muc_fang
 * @Description:
 * @date 2023/12/1919:43
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class GoodsPaySuccessEvent implements Serializable {
    /**
     * 订单ID(主键)
     */
    private Long orderId;
    /**
     * 交易额(元)
     *
     * <p>BI OverviewDO(首页实时概况) gmv 增量, 由支付侧携带。</p>
     */
    private BigDecimal amount;
    /**
     * 归属渠道商账号(该订单的渠道分销来源), 无渠道来源为 null
     * @ext 支付成功后由订单渠道来源携带; BI 渠道商订单金额/订单数按此归属
     */
    private Long channelId;
    /**
     * 支付单身份(余额扣减钱包主体), 存量单无身份时生产端归一为 CHANNEL
     * @ext 余额支付编排按此区分渠道商(CHANNEL)/脉脉通渠道商(MMT_CHANNEL)钱包
     */
    private AccountEnum.Identity identity;
    /**
     * SKU订单分润信息
     */
    private List<SkuOrderMessageVO> skuOrderList;
    /**
     * 交易单支付成功信息
     */
    private List<OrderMessageVO> spuOrderList;
    /**
     * 业务真实发生时间(支付成功时刻; BI 宽表 eventTime 口径)
     */
    private LocalDateTime occurredAt;
}
