package com.newzkl.platform.base.biz.ai.model.bi;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * BI 查询请求（AI 组装的查询条件，传给 BiDataProvider）
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BiQueryRequest {

    /**
     * 宽表 DO 的全限定类名
     * @ext 对应 BiTableMeta.className
     */
    private String className;

    /**
     * 要查询的字段列表
     */
    private List<String> selectFields;

    /**
     * 过滤条件
     * @ext 形如 {field, op, value}
     */
    private List<Condition> conditions;

    /**
     * 分组字段列表
     */
    private List<String> groupByFields;

    /**
     * 排序
     * @ext 形如 {field, direction}
     */
    private List<OrderBy> orderBy;

    /**
     * 返回条数限制
     */
    private Integer limit;

    /**
     * 时间范围起始
     * @ext 可选
     */
    private LocalDateTime dateFrom;

    /**
     * 时间范围结束
     * @ext 可选
     */
    private LocalDateTime dateTo;

    /**
     * 过滤条件
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Condition {

        /**
         * 字段名
         */
        private String field;

        /**
         * 操作符
         */
        private String op;

        /**
         * 比较值
         */
        private Object value;
    }

    /**
     * 排序项
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderBy {

        /**
         * 排序字段
         */
        private String field;

        /**
         * 排序方向
         */
        private String direction;
    }
}
