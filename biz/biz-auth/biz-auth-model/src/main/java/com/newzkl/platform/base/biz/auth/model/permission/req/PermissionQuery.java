package com.newzkl.platform.base.biz.auth.model.permission.req;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.auth.PermissionEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import java.util.Collection;
import java.util.List;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 角色分页查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class PermissionQuery extends BizPageQuery {

    /**
     * 所属端
     */
    private AccountEnum.Client client;

    /**
     * 权限类型
     */
    private PermissionEnum.Type type;

    /**
     * 权限编码集合
     */
    private List<String> codeList;

    public void setCode(String code){
        this.codeList = doWrapperList(codeList, code);
    }

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "sort", "ASC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
