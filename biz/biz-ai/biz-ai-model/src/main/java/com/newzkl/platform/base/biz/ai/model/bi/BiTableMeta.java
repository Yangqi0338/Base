package com.newzkl.platform.base.biz.ai.model.bi;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * BI 字段元数据（描述一个宽表的全部字段信息，供 AI 组装查询）
 *
 * <p>每个身份（如供应商）的每个宽表（如 SupplierGoodsSalesDO）对应一个实例。
 * 由 BiDataProvider SPI 按需提供，供 AI 组装查询使用</p>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BiTableMeta {

    /**
     * 宽表 DO 的全限定类名
     * @ext 如 com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierGoodsSalesDO
     */
    private String className;

    /**
     * 身份
     * @ext 取值 SUPPLIER/CHANNEL/ADMIN 等
     */
    private String identity;

    /**
     * 表的业务描述
     * @ext 给 AI 看
     */
    private String description;

    /**
     * 必传条件字段
     * @ext 系统自动注入, 如 client/accountId/eventTime
     */
    private List<FieldMeta> requiredConditions;

    /**
     * 分组字段
     * @ext 如 spuId, 用于 GROUP BY; 也是卡片展示的维度条件
     */
    private List<FieldMeta> windowFields;

    /**
     * 可选过滤字段
     * @ext AI 可按需加 WHERE 条件
     */
    private List<FieldMeta> filterFields;

    /**
     * 度量字段
     * @ext 可聚合的数值字段, 如 salesCount/salesAmount
     */
    private List<FieldMeta> metricFields;

    /**
     * 时间字段
     * @ext 用于日期范围过滤
     */
    private List<FieldMeta> timeFields;

    /**
     * 派生指标
     * @ext 由基础字段组合计算, 如退货率/客单价
     */
    private List<DerivedMetric> derivedMetrics;

    /**
     * 单个字段的元数据
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldMeta {

        /**
         * 字段名
         */
        private String name;

        /**
         * 字段类型
         */
        private String type;

        /**
         * 字段业务描述
         */
        private String description;

        /**
         * 是否必传
         */
        private boolean required;

        /**
         * 是否可聚合
         */
        private boolean aggregable;

        /**
         * 是否可分组
         */
        private boolean groupable;

        /**
         * 默认值
         */
        private String defaultValue;

        /**
         * 单位
         */
        private String unit;

        /**
         * AI 使用提示
         */
        private String aiHint;
    }

    /**
     * 派生指标（由基础字段组合计算）
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DerivedMetric {

        /**
         * 指标名
         */
        private String name;

        /**
         * 计算公式
         */
        private String formula;

        /**
         * 单位
         */
        private String unit;

        /**
         * AI 使用提示
         */
        private String aiHint;
    }
}
