package com.newzkl.platform.base.biz.ai.model.selection;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PalletScopeEnum;

import java.util.List;

/**
 * 渠道商选品范围回筛结果（本域视角，跨域取数经端口映射后的结果）
 *
 * <p>面向召回的候选商品集判定，不承载市场全量可选商品</p>
 *
 * @param scope  范围类型（全平台 / 绑定市场）
 * @param spuIds 候选中属于选品范围的商品 ID 子集（全平台时等同候选集）
 * @author KC
 */
public record SelectionScope(PalletScopeEnum.Scope scope, List<Long> spuIds) {
}