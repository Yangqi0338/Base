package com.newzkl.platform.base.biz.ai.model.visibility;

/**
 * 商品可见性开关（本域视角，跨域取数经端口映射后的结果）
 *
 * <p>两个开关分别服务 C 端导购与选品助手的检索口径</p>
 *
 * @param clientVisible 是否存在渠道商已上架铺货
 * @param saleable      商品是否未被平台或供应商下架
 * @author KC
 */
public record SpuVisibility(boolean clientVisible, boolean saleable) {
}