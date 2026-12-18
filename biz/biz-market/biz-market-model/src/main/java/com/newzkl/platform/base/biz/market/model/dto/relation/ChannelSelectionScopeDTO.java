package com.newzkl.platform.base.biz.market.model.dto.relation;

import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.Data;

import java.util.List;

/**
 * 渠道商选品范围回筛结果
 *
 * <p>面向入参候选商品集判定，不承载市场全量可选商品</p>
 *
 * @author KC
 */
@Data
public class ChannelSelectionScopeDTO {

    /** 选品范围类型（全平台 / 绑定市场）
     * @ext 取自财务配置 palletScope, null 时按 ALL_PLATFORM 处理
     */
    private ChannelEnum.PalletScope palletScope;

    /** 候选中属于选品范围的商品 ID 子集
     * @ext 内部渠道按本地全部或普通市场筛选，租户渠道按专属市场或专属加授权市场筛选
     */
    private List<Long> spuIds;
}
