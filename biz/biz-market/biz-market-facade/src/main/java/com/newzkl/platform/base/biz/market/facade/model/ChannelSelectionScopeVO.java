package com.newzkl.platform.base.biz.market.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PalletScopeEnum;
import lombok.Data;

import java.util.List;

/**
 * 渠道商选品范围（对外契约）
 *
 * @author KC
 */
@Data
public class ChannelSelectionScopeVO {

    /** 选品范围类型（全平台 / 绑定市场）
     * @ext 取自财务配置 palletScope, null 时按 ALL_PLATFORM 处理
     */
    private PalletScopeEnum.Scope scope;

    /** 绑定市场下的可选商品 ID 并集
     * @ext ALL_PLATFORM 时为空列表(代表不限制)
     */
    private List<Long> spuIds;
}
