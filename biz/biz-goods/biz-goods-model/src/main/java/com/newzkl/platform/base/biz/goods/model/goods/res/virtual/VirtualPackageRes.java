package com.newzkl.platform.base.biz.goods.model.goods.res.virtual;

import com.newzkl.platform.base.biz.goods.model.goods.entity.VirtualPackageDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 通用套餐出参
 */
@Data
public class VirtualPackageRes extends VirtualPackageDTO {

    /**
     * 额度单位文案: 个 / 算力 / 次
     */
    private String quotaUnit;

    /**
     * 实际到账额度 = 基础额度 + 赠送额度
     */
    private Long totalQuota;

    /**
     * 当前账号已购次数
     * @ext 本期无下单支付链路, 固定为 0
     */
    private Long purchasedCount;

    /**
     * 席位原价 (元/个)
     * @ext 仅席位套餐的供应商/渠道商可售查询填充, 其余场景为空
     */
    private Money seatOriginalPrice;

    /**
     * 席位最小购买数量
     * @ext 仅席位套餐的供应商/渠道商可售查询填充, 其余场景为空
     */
    private Integer purchaseMinimumNum;
}
