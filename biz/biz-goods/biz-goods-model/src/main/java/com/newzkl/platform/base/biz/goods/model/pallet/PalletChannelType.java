package com.newzkl.platform.base.biz.goods.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 货盘渠道类型
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletChannelType {
    /**
     * 渠道类型
     */
    private String channelType;
    /**
     * 渠道名称
     */
    private String channelName;
    /**
     * 状态
     */
    private Integer state;
}
