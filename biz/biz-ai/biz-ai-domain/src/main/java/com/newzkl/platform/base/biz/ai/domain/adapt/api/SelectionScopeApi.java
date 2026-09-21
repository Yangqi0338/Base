package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.selection.SelectionScope;

/**
 * 选品范围出站端口（渠道商可选商品范围，由 infrastructure 跨域取数实现）
 *
 * @author KC
 */
public interface SelectionScopeApi {

    /**
     * 查询渠道商选品范围
     *
     * @param channelId 渠道商账号 ID
     * @return 范围标记 + 绑定市场时可选商品 ID 并集（全平台时商品集为空列表）
     */
    SelectionScope querySelectionScope(Long channelId);
}
