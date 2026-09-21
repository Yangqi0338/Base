package com.newzkl.platform.base.biz.market.model.dto.relation;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PalletScopeEnum;
import lombok.Data;

import java.util.List;

/**
 * 渠道商选品范围
 *
 * @author KC
 */
@Data
public class ChannelSelectionScopeDTO {

    /** 选品范围类型（全平台 / 绑定市场）
     * @ext 取自财务配置 palletScope, null 时按 ALL_PLATFORM 处理
     */
    private PalletScopeEnum.Scope scope;

    /** 绑定市场下的可选商品 ID 并集
     * @ext ALL_PLATFORM 时为空列表(代表不限制), BIND_MARKET 时由市场绑定与市场商品关系一条 join 查出
     */
    private List<Long> spuIds;
}
