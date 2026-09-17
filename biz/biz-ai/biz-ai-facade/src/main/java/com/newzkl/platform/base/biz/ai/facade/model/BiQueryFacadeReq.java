package com.newzkl.platform.base.biz.ai.facade.model;

import java.util.List;
import java.util.Map;

/**
 * BI 查询请求（facade 层，跨域调用用）
 *
 * @param className 宽表 DO 全限定类名
 * @param identity  身份标识
 * @param accountId 账号 ID（租户隔离必传）
 * @param selectFields 要查的字段
 * @param conditions   过滤条件 [{field, op, value}]
 * @param groupByFields 分组字段
 * @param orderBy  排序 [{field, direction}]
 * @param limit    返回条数
 * @param dateFrom 时间起始
 * @param dateTo   时间结束
 * @author KC
 */
public record BiQueryFacadeReq(
        String className,
        String identity,
        Long accountId,
        List<String> selectFields,
        List<Map<String, Object>> conditions,
        List<String> groupByFields,
        List<Map<String, String>> orderBy,
        Integer limit,
        String dateFrom,
        String dateTo
) {
}
