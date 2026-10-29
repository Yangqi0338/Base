package com.newzkl.platform.base.biz.auth.model.permission.req;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.auth.PermissionEnum;
import lombok.Data;


import lombok.EqualsAndHashCode;
import java.util.List;


import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 权限关系查询条件
 *
 * <p>汇聚 {@code PermissionRelationDAO} 原 {@code getLw(client, type, sources)} 与
 * {@code getLwByTarget(client, type, targets)} 两处入参: 来源集合与目标集合互斥使用,
 * 为空时不追加对应 IN 条件。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PermissionRelationQuery extends QuerySupport {

    /**
     * 所属端
     * @ext 为空则不限端
     */
    private AccountEnum.Client client;

    /**
     * 关系类型
     */
    private PermissionEnum.RelationType type;

    /**
     * 源对象标识集合
     */
    private List<String> sourceList;

    /**
     * 目标对象标识集合
     */
    private List<String> targetList;
}
