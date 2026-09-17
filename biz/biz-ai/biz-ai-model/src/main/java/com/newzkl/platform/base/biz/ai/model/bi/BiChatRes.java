package com.newzkl.platform.base.biz.ai.model.bi;

import java.util.List;
import java.util.Map;

/**
 * BI 查询响应
 *
 * @param sql       AI 生成的 SQL（已通过白名单校验）
 * @param summary   AI 自然语言解读
 * @param rows      查询结果（每行一个 Map）
 * @param rowCount  总行数
 * @author KC
 */
public record BiChatRes(
        String sql,
        String summary,
        List<Map<String, Object>> rows,
        int rowCount
) {
}
