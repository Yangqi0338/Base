package com.newzkl.platform.base.common.ddd.facade;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Opt;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.AssertTrue;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/**
 * Facade 分页查询基类
 *
 * <p>从 Web 查询模型复制分页、ID 集合和排序字段，避免 facade 契约继承 Web 入参；
 * 租户范围由 {@code TenantContext} 控制，不在查询模型中显式传递 tenantId。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FacadePageQuery extends RpcReq {

    private static final long serialVersionUID = 1L;

    public FacadePageQuery() {
        resetQueryList();
    }

    /**
     * 当前页
     */
    private Integer pageNo = 0;

    /**
     * 每页数量
     */
    private Integer pageSize = 0;

    /**
     * 不分页
     */
    private boolean nonPaged = false;

    /**
     * 主键集合
     */
    private List<Long> idList;

    /**
     * 账号 ID 集合
     */
    private List<Long> accountIdList;

    /**
     * 排序字段
     */
    private List<String> sortField;

    /**
     * 排序方式，与排序字段按下标对应
     */
    private List<String> sortMode;

    public Long getAccountId() {
        return CollUtil.getFirst(accountIdList);
    }

    public void setAccountId(Long accountId) {
        this.accountIdList = doWrapperList(accountIdList, accountId);
    }

    public Long getId() {
        return CollUtil.getFirst(idList);
    }

    public void setId(Long id) {
        this.idList = doWrapperList(idList, id);
    }

    /**
     * 设置是否不分页
     *
     * @param nonPaged 是否不分页
     * @param <T>      查询类型
     * @return 当前对象
     */
    public <T extends FacadePageQuery> T setNonPaged(boolean nonPaged) {
        this.nonPaged = nonPaged;
        if (nonPaged) {
            resetQueryList();
        }
        return (T) this;
    }

    /**
     * 重置为普通分页
     *
     * @param <T> 查询类型
     * @return 当前对象
     */
    public <T extends FacadePageQuery> T reset() {
        this.pageNo = 1;
        this.pageSize = 10;
        return (T) this;
    }

    /**
     * 重置为不分页
     *
     * @param <T> 查询类型
     * @return 当前对象
     */
    public <T extends FacadePageQuery> T resetOnlyPage() {
        this.pageNo = 0;
        this.pageSize = -1;
        return (T) this;
    }

    /**
     * 重置为查单条
     *
     * @param <T> 查询类型
     * @return 当前对象
     */
    public <T extends FacadePageQuery> T resetQuerySingle() {
        this.pageNo = 0;
        this.pageSize = 1;
        return (T) this;
    }

    /**
     * 重置为不分页查询列表
     *
     * @param <T> 查询类型
     * @return 当前对象
     */
    public <T extends FacadePageQuery> T resetQueryList() {
        this.pageNo = 1;
        this.pageSize = Integer.MAX_VALUE;
        return (T) this;
    }

    /**
     * 重置为不分页查询列表，指定每页数量
     *
     * @param pageSize 每页数量
     * @param <T>      查询类型
     * @return 当前对象
     */
    public <T extends FacadePageQuery> T resetQueryList(Integer pageSize) {
        this.pageNo = 1;
        this.pageSize = pageSize;
        return (T) this;
    }

    /**
     * 从 Web 分页查询复制分页与排序参数
     *
     * @param pageQuery 来源分页查询
     * @param <T>       查询类型
     * @return 当前对象
     */
    public <T extends FacadePageQuery> T reset(PageQuery pageQuery) {
        Integer sourcePageNo = pageQuery.getPageNo();
        Integer sourcePageSize = pageQuery.getPageSize();
        this.pageNo = sourcePageNo == null || sourcePageNo < 1 ? 1 : sourcePageNo;
        this.pageSize = sourcePageSize == null || sourcePageSize < 1 ? 10 : sourcePageSize;
        this.nonPaged = pageQuery.isNonPaged();
        this.sortField = pageQuery.getSortField();
        this.sortMode = pageQuery.getSortMode();
        return (T) this;
    }

    /**
     * 未显式指定排序字段时，初始化默认排序
     *
     * @param field  排序字段
     * @param isDesc 是否倒序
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
     * 追加倒序排序字段
     *
     * @param field 排序字段
     */
    public void addDescSortField(String field) {
        addSortField(field, "DESC");
    }

    /**
     * 追加正序排序字段
     *
     * @param field 排序字段
     */
    public void addSortField(String field) {
        addSortField(field, "ASC");
    }

    /**
     * 设置排序字段，并把驼峰字段转为下划线格式
     *
     * @param sortField 排序字段列表
     */
    public void setSortField(List<String> sortField) {
        if (CollUtil.isEmpty(sortField)) {
            return;
        }
        if (this.sortField == null) {
            this.sortField = CollUtil.newArrayList();
        }
        sortField.forEach(field -> this.sortField.add(toRealSortField(field)));
    }

    /**
     * 校正分页参数
     *
     * @return true 表示分页参数合法
     */
    @AssertTrue(message = "分页参数错误")
    public boolean isParamsValid() {
        if (nonPaged) {
            return true;
        }
        return (pageNo != null && pageNo > 0) && (pageSize != null && pageSize > 0);
    }

    /**
     * 追加倒序排序字段
     *
     * @param field 排序字段
     */
    public void addDescSortField(SortField field) {
        addSortField(StrUtil.toStringOrNull(field.getCode()), "DESC");
    }

    /**
     * 追加正序排序字段
     *
     * @param field 排序字段
     */
    public void addSortField(SortField field) {
        addSortField(StrUtil.toStringOrNull(field.getCode()), "ASC");
    }

    /**
     * 排序字段定义
     */
    public interface SortField {

        String getField();

        Integer getCode();

        /**
         * 获取默认排序方式
         *
         * @return ASC / DESC；返回 null 时使用 sortMode 同下标值
         */
        default String getMode() {
            return null;
        }
    }

    private void addSortField(String field, String mode) {
        if (StrUtil.isBlank(field)) {
            return;
        }
        if (sortField == null) {
            sortField = new ArrayList<>();
        }
        if (sortMode == null) {
            sortMode = new ArrayList<>();
        }
        sortField.add(field);
        sortMode.add(mode);
    }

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

    public static <T> List<T> doWrapperList(List<T> list, T value) {
        return CollUtil.setOrAppend(Opt.ofNullable(list).orElse(CollUtil.newArrayList()), 0, value);
    }
}
