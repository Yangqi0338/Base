package com.newzkl.platform.base.biz.ai.model.selection;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PalletScopeEnum;

import java.util.List;

/**
 * 渠道商选品范围（本域视角，跨域取数经端口映射后的结果）
 *
 * @param scope  范围类型（全平台 / 绑定市场）
 * @param spuIds 绑定市场下可选商品 ID 并集（全平台时为空列表，代表不限制）
 * @author KC
 */
public record SelectionScope(PalletScopeEnum.Scope scope, List<Long> spuIds) {
}
