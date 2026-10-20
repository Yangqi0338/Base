package com.newzkl.platform.base.biz.auth.model.permission.req;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.auth.PermissionEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Collection;
import java.util.List;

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
}
