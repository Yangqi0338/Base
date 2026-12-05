package com.newzkl.platform.base.biz.auth.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.util.Collection;

/**
 * 账号权限缓存端口
 */
public interface CacheApi {

    /**
     * 清除账号权限与角色缓存
     *
     * @param client     所属端
     * @param accountIds 账号ID集合
     */
    void permissionEvict(AccountEnum.Client client, Collection<Long> accountIds);
}
