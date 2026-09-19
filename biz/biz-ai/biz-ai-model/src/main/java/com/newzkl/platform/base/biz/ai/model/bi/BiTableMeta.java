package com.newzkl.platform.base.biz.ai.model.bi;

import java.util.List;

/**
 * BI 字段元数据（描述一个宽表的全部字段信息，供 AI 组装查询）
 *
 * <p>每个身份（如供应商）的每个宽表（如 SupplierGoodsSalesDO）对应一个实例。
 * 由 BiDataProvider SPI 按需提供，供 AI 组装查询使用</p>
 *
 * @param className          宽表 DO 的全限定类名（如 "com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierGoodsSalesDO"）
 * @param identity           身份（SUPPLIER/CHANNEL/ADMIN 等）
 * @param description        表的业务描述（给 AI 看）
 * @param requiredConditions 必传条件字段（系统自动注入，如 client/accountId/eventTime）
 * @param windowFields       分组字段（如 spuId，用于 GROUP BY；也是卡片展示的维度条件）
 * @param filterFields       可选过滤字段（AI 可按需加 WHERE 条件）
 * @param metricFields       度量字段（可聚合的数值字段，如 salesCount/salesAmount）
 * @param timeFields         时间字段（用于日期范围过滤）
 * @param derivedMetrics     派生指标（由基础字段组合计算，如退货率、客单价）
 * @author KC
 */
public record BiTableMeta(
        String className,
        String identity,
        String description,
        List<FieldMeta> requiredConditions,
        List<FieldMeta> windowFields,
        List<FieldMeta> filterFields,
        List<FieldMeta> metricFields,
        List<FieldMeta> timeFields,
        List<DerivedMetric> derivedMetrics
) {

    /**
     * 单个字段的元数据
     */
    public record FieldMeta(
            String name,
            String type,
            String description,
            boolean required,
            boolean aggregable,
            boolean groupable,
            String defaultValue,
            String unit,
            String aiHint
    ) {}

    /**
     * 派生指标（由基础字段组合计算）
     */
    public record DerivedMetric(
            String name,
            String formula,
            String unit,
            String aiHint
    ) {}
}
