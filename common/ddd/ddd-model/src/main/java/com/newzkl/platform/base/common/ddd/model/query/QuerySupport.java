package com.newzkl.platform.base.common.ddd.model.query;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Opt;
import cn.hutool.core.lang.func.Func1;
import cn.hutool.core.lang.func.LambdaUtil;
import cn.hutool.core.text.StrJoiner;
import cn.hutool.core.util.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * @author god
 */
@Data
@Slf4j
public class QuerySupport {
    /**
     * 排序字段
     */
    private List<String> sortField;
    /**
     * 排序方式 : 与排序字段按下标一一对应
     */
    private List<String> sortMode;
    /**
     * 分组字段
     */
    @JsonIgnore
    private List<String> groupField;
    /*
     * 字段
     * */
    private List<String> field;

    /**
     * 限制返回行数(可空)
     *
     * <p>分组排行类查询用: 与 {@link #sortField} 配合在 SQL 侧取 TOP-N(如"按销售额取前 10 个商品");
     * 为空时不拼 LIMIT。注意: 跨表(实时表 + 日表)合并的指标, SQL 侧 LIMIT 只能限制单表,
     * 全局 TOP-N 必须在合并后重排截取 —— 见 plugin-bi 的商品销售排行实现</p>
     */
    private Integer limit;

    /**
     * 初始化默认排序字段
     * @ext 当sortField为空时才设置
     * @param field  排序字段名
     * @param isDesc 是否降序
     */
    public void initSortField(String field, boolean isDesc) {
        if (CollUtil.isNotEmpty(sortField)) {
            return;
        }
        if (isDesc) {
            addDescSortField(field);
        } else {
            addSortField(field);
        }
    }

    /**
     * 设置排序字段列表
     * @ext 追加方式，每个字段单独解析
     * @param sortField 排序字段列表
     */
    public void setSortField(List<String> sortField) {
        if (CollUtil.isEmpty(sortField)) return;
        if (this.sortField == null) {
            this.sortField = CollUtil.newArrayList();
        }
        sortField.forEach(field -> this.sortField.add(toRealSortField(field)));
    }

    /**
     * 前端排序字段兼容: 数字码原样保留, 驼峰列名转下划线
     *
     * <p>只在本 setter(接口入参绑定)转换, 不放 getSortItems: 程序内 addSortField 可能传入
     * SQL 别名或表达式(如 XML 中的 maxProfit / RAND()), 统一转换会破坏这些排序</p>
     *
     * @param field 排序字段
     * @return 真实排序字段
     */
    private static String toRealSortField(String field) {
        if (StrUtil.isBlank(field) || NumberUtil.isNumber(field)) {
            return field;
        }
        for (int i = 0; i < field.length(); i++) {
            if (Character.isUpperCase(field.charAt(i))) {
                return StrUtil.toUnderlineCase(field);
            }
        }
        return field;
    }

    /**
     * 添加降序排序字段
     *
     * @param field 排序字段名
     */
    public void addDescSortField(String field) {
        addSortField(field, true);
    }
    public void addDescSortField(SortField field) {
        addSortField(StrUtil.toStringOrNull(field.getCode()), true);
    }
    public <T> void addDescSortField(Function<T,?> function) {
        addSortField(LambdaUtil.getFieldName(function::apply), true);
    }

    /**
     * 添加升序排序字段
     *
     * @param field 排序字段名
     */
    public void addSortField(String field) {
        addSortField(field, false);
    }

    /**
     * 添加升序排序字段
     *
     * @param field 排序字段名
     */
    public void addSortField(SortField field) {
        addSortField(StrUtil.toStringOrNull(field.getCode()), false);
    }


    /**
     * 添加排序字段，可指定排序方向
     *
     * @param field  排序字段名
     * @param isDesc 是否降序
     */
    public void addSortField(String field, boolean isDesc) {
        this.sortField = add(this.sortField, field);
        this.sortMode = add(this.sortMode, isDesc ? "DESC" : "ASC");
    }

    /**
     * 添加分组字段
     *
     * @param fields 分组字段名
     */
    public void addGroupField(String... fields) {
        this.groupField = add(this.groupField, fields);
    }

    /**
     * 添加分组字段
     *
     * @param functions 分组字段名
     */
    @SafeVarargs
    public final <T> void addGroupField(Func1<T, ?>... functions) {
        this.groupField = addFunc(this.groupField, functions);
    }

    private static List<String> add(List<String> field, String... functions) {
        if (ArrayUtil.isEmpty(functions)) return field;
        List<String> list = field;
        if (CollUtil.isEmpty(field)) {
            list = new ArrayList<>();
        }
        list.addAll(Arrays.asList(functions));
        return list;
    }

    @SafeVarargs
    private static <T> List<String> addFunc(List<String> field, Func1<T, ?>... functions) {
        if (ArrayUtil.isEmpty(functions)) return field;
        List<String> list = field;
        if (CollUtil.isEmpty(field)) {
            list = new ArrayList<>();
        }
        for (Func1<T, ?> function : functions) {
            String fieldName = StrUtil.toUnderlineCase(LambdaUtil.getFieldName(function));
            list.add(fieldName);
        }
        return list;
    }

    public void addField(String... fields) {
        this.field = add(this.field, fields);
    }

    public void addField(String field, String key) {
        addField(field + " as " + key);
    }

    @SafeVarargs
    public final <T> void addField(Function<T, ?>... functions) {
        for (Function<T, ?> function : functions) {
            String fieldName = StrUtil.toUnderlineCase(LambdaUtil.getFieldName(function::apply));
            this.field = add(this.field, fieldName);
        }
    }

    /**
     * 添加sum字段
     * @ext 字符串数组
     * @param fields 字段名数组
     */
    public void addSumField(String... fields) {
        for (String field : fields) {
            if (!StrUtil.containsIgnoreCase(field, "SUM")) {
                field = String.format("SUM(%s) AS %s",field, field);
            }
            this.field = add(this.field, field);
        }
    }

    @SafeVarargs
    public final <T> void addSumField(Function<T, ?>... functions) {
        for (Function<T, ?> function : functions) {
            String fieldName = StrUtil.toUnderlineCase(LambdaUtil.getFieldName(function::apply));
            this.field = add(this.field, fieldName);
        }
    }

    /**
     * 构建排序项列表
     *
     * <p>无 sortField 时: 查询内部 SortField 枚举声明了 -1 默认字段则用之,
     * 否则固定 id DESC。显式 sortField 时逐个解析数字编码, 方向优先取
     * {@link SortField#getMode()}, 为空再取 sortMode 同下标值。</p>
     *
     * @return 排序项; 分组/聚合查询无显式排序时返回空列表
     */
    public List<SortItem> getSortItems() {
        List<SortItem> items = new ArrayList<>();
        List<String> fieldList = sortField;
        List<String> modeList = sortMode;

        if (CollUtil.isEmpty(fieldList)) {
            if (CollUtil.isNotEmpty(groupField) || hasAggregateField()) {
                return items;
            }
            SortField defaultSortField = findSortFieldEnumByCode(getClass(), -1);
            String defaultField = "id";
            String defaultMode = null;
            if (defaultSortField != null) {
                defaultField = defaultSortField.getField();
                // -1 是默认排序约定, 配置为空属技术错误, 直接暴露而非静默丢排序
                if (StrUtil.isBlank(defaultField)) {
                    throw new IllegalStateException("排序枚举 code=-1 未配置 field: " + getClass().getName());
                }
                defaultMode = defaultSortField.getMode();
            }

            fieldList = StrUtil.split(defaultField, ',');
            modeList = StrUtil.split(defaultMode == null ? "DESC" : defaultMode, ',');
        }

        String currentMode = null;
        for (int i = 0; i < fieldList.size(); i++) {
            String rawField = fieldList.get(i);
            String field = rawField;
            String mode = CollUtil.get(modeList, i);
            if (NumberUtil.isNumber(rawField)) {
                Integer code = NumberUtil.parseInt(rawField);
                SortField sortFieldEnum = findSortFieldEnumByCode(getClass(), code);
                if (sortFieldEnum == null) {
                    log.warn("排序码未命中查询内部 SortField 枚举, 已跳过: query={}, code={}",
                            getClass().getName(), rawField);
                    continue;
                }
                field = sortFieldEnum.getField();
                String enumMode = sortFieldEnum.getMode();
                // 方向优先级: 前端 sortMode > 枚举 mode > getSortItems 兜底 DESC
                if (StrUtil.isBlank(mode) && StrUtil.isNotBlank(enumMode)) {
                    mode = enumMode;
                }
            }
            if (StrUtil.isBlank(field)) {
                continue;
            }
            if (StrUtil.isNotBlank(mode)) {
                currentMode = mode;
            }
            items.add(new SortItem(field.trim(), currentMode == null ? "DESC" : currentMode));
        }
        return items;
    }

    /**
     * 构建排序 SQL
     *
     * @return 形如 {@code order by xxx ASC,id DESC}; 无排序时返回空串
     */
    public String getSortSQL() {
        List<SortItem> items = getSortItems();
        if (CollUtil.isEmpty(items)) {
            return "";
        }
        StrJoiner sortSQL = new StrJoiner(",", "order by ", "");
        items.forEach(item -> sortSQL.append(item.field() + " " + item.mode()));
        return sortSQL.toString();
    }

    /**
     * 排序项
     *
     * @param field 排序字段
     * @param mode  排序方向
     */
    public record SortItem(String field, String mode) {
    }

    /**
     * 是否包含聚合字段
     *
     * @return true 表示存在 SUM/COUNT/AVG/MAX/MIN 字段
     */
    private boolean hasAggregateField() {
        if (CollUtil.isEmpty(field)) {
            return false;
        }
        return field.stream().anyMatch(item -> StrUtil.containsAnyIgnoreCase(item,
                "SUM(", "COUNT(", "AVG(", "MAX(", "MIN("));
    }

    public String getGroupSQL() {
        StrJoiner groupSQL = new StrJoiner(",", "group by ", "");
        groupSQL.setEmptyResult("");

        if (CollUtil.isNotEmpty(groupField)) {
            groupField.forEach((field)-> {
                if (!getCountField().equals(field)) {
                    groupSQL.append(field);
                }
            });
        }
        return groupSQL.toString();
    }

    public String getFieldSQL() {
        StrJoiner fieldSQL = new StrJoiner(", ", "", "");
        fieldSQL.setEmptyResult("");

        if (CollUtil.isNotEmpty(groupField)) {
            if (!groupField.contains(getCountField())) {
                addCountField();
            }
            for (int i = 0; i < groupField.size(); i++) {
                String field = groupField.get(i);
                fieldSQL.append(String.format("%s AS count%s", field, i));
            }
        }

        // field 项原样拼接: 裸列名以列名为结果键(可映射回实体), 已带别名(如 SUM(x) AS x)的按调用方声明保留
        if (CollUtil.isNotEmpty(this.field)) {
            this.field.forEach(fieldSQL::append);
        }
        return fieldSQL.toString();
    }

    /**
     * field只允许下划线
     */
    public static String formatField(String source) {
        return StrUtil.toUnderlineCase(source);
    }

    public void buildFieldSQL(Class<?> resClazz) {
        Field[] fields = ReflectUtil.getFieldsDirectly(resClazz, false);
        for (Field field : fields) {
            addField(StrUtil.toUnderlineCase(field.getName()));
        }
    }

    public String getCountField() {
        return "count(*)";
    }

    public void addCountField() {
        addGroupField(getCountField());
    }

    public String buildInSQL(String fieldName) {
        Object fieldValue = ReflectUtil.getFieldValue(this, fieldName);
        if (fieldValue == null) {
            return "in ('空数据填充值')";
        } else {
            if (fieldValue instanceof List) {
                return "in (" + CollUtil.join((List<?>) fieldValue, ",") + ")";
            } else {
                return "= " + fieldValue;
            }
        }
    }

    public String buildInSQL(List<?> list, String prefix) {
        if (ObjectUtil.isEmpty(list)) {
            return "";
        } else {
            try {
                return " AND " + prefix + " in (" + CollUtil.join(list, ",") + ")";
            } catch (Exception e) {
                return "";
            }
        }
    }

    public String buildInSQL(String fieldName, String prefix) {
        Object fieldValue = ReflectUtil.getFieldValue(this, fieldName);
        if (ObjectUtil.isEmpty(fieldValue)) {
            return "";
        } else {
            try {
                prefix = " AND " + prefix;
                if (fieldValue instanceof List) {
                    return prefix + " in (" + CollUtil.join((List<?>) fieldValue, ",") + ")";
                } else {
                    return prefix + " = " + fieldValue;
                }
            } catch (Exception e) {
                return "";
            }
        }
    }

    public String buildBetweenSQL(String sqlField, String lFieldName, String rFieldName) {
        Object lValue = ReflectUtil.getFieldValue(this, lFieldName);
        Object rValue = ReflectUtil.getFieldValue(this, rFieldName);
        boolean lNotEmpty = ObjectUtil.isNotEmpty(lValue);
        boolean rNotEmpty = ObjectUtil.isNotEmpty(rValue);
        String betweenSQL = "";
        if (lNotEmpty || rNotEmpty) {
            if (lNotEmpty && rNotEmpty) {
                betweenSQL = sqlField + " between " + lValue + " and " + rValue;
            } else if (lNotEmpty) {
                betweenSQL = sqlField + " >= " + lValue;
            } else {
                betweenSQL = sqlField + " < " + rValue;
            }
            betweenSQL = " AND " + betweenSQL;
        }
        return betweenSQL;
    }

    /**
     * 查找查询类内部声明了指定编码的排序枚举常量
     *
     * @param clazz 查询类
     * @param code  排序编码
     * @return 匹配的排序枚举常量; 未声明时返回 null
     */
    private SortField findSortFieldEnumByCode(Class<?> clazz, Integer code) {
        if (clazz == null) {
            return null;
        }
        for (Class<?> innerClass : clazz.getDeclaredClasses()) {
            if (!innerClass.isEnum() || !SortField.class.isAssignableFrom(innerClass)) {
                continue;
            }
            for (Object constant : innerClass.getEnumConstants()) {
                SortField sortFieldEnum = (SortField) constant;
                if (sortFieldEnum.getCode() != null && sortFieldEnum.getCode().equals(code)) {
                    return sortFieldEnum;
                }
            }
        }
        return null;
    }

    /* 赋值 */
    public <T extends QuerySupport> T reset(QuerySupport querySupport) {
        this.sortField = querySupport.getSortField();
        this.sortMode = querySupport.getSortMode();
        return (T) this;
    }

    public interface SortField {
        String getField();
        Integer getCode();

        /**
         * 按编码取排序方向
         * @return ASC / DESC; 返回 null 时使用 Query 的 sortMode 同下标值
         */
        default String getMode() {
            return null;
        }
    }

    /* -------------- 以下为工具方法 -------------- */

    public static <T> List<T> doWrapperList(List<T> list, T obj) {
        return CollUtil.setOrAppend(Opt.ofNullable(list).orElse(CollUtil.newArrayList()), 0, obj);
    }

    public <T> List<T> wrapList(List<T> list, T obj) {
        return CollUtil.setOrAppend(Opt.ofNullable(list).orElse(CollUtil.newArrayList()), 0, obj);
    }

    public <T> List<T> add(List<T> list, T obj) {
        List<T> newList = Opt.ofNullable(list).orElse(CollUtil.newArrayList());
        // 添加元素到末尾
        return CollUtil.setOrAppend(newList, newList.size(), obj);
    }
}
