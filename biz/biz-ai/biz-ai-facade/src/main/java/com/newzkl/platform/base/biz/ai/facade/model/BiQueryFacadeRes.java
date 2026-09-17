package com.newzkl.platform.base.biz.ai.facade.model;

import java.util.List;
import java.util.Map;

/**
 * BI 查询响应（facade 层，跨域调用用）
 *
 * @param rows     查询结果（每行一个 Map）
 * @param rowCount 总行数
 * @author KC
 */
public record BiQueryFacadeRes(
        List<Map<String, Object>> rows,
        int rowCount
) {
}
