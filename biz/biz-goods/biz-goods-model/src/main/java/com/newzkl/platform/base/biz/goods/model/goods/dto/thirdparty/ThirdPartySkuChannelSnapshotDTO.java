package com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 第三方商品 SKU 渠道同步快照
 *
 * @author KC
 */
@Data
public class ThirdPartySkuChannelSnapshotDTO implements Serializable {

    /**
     * 外部渠道类型
     */
    private String channelType;

    /**
     * 供货价
     */
    private Money supplyPrice;

    /**
     * 市场价
     */
    private Money marketPrice;

    /**
     * 渠道销售状态 0 不可售 1 可售
     */
    private Integer salesStatus;

    /**
     * 外部商品编码
     */
    private String itemCode;

    /**
     * 单笔最小购买数量
     */
    private Integer minBuyNum;
}
