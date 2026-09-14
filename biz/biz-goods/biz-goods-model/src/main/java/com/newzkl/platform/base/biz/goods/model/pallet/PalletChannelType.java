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
    private String channelType;
    private String channelName;
    private Integer state;
}