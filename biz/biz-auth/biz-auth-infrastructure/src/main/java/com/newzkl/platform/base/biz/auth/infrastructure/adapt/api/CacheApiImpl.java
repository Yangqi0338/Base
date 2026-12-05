package com.newzkl.platform.base.biz.auth.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.auth.domain.adapt.api.CacheApi;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

import java.util.Collection;

/**
 * 账号权限缓存实现
 */
@Component("authCacheApi")
public class CacheApiImpl implements CacheApi {

    @Override
    public void permissionEvict(AccountEnum.Client client, Collection<Long> accountIds) {
        String clientCode = client.getCode();
        for (Long id : accountIds) {
            RedisUtil.del(RedisEnum.Key.ACCOUNT_PERM.getCode(clientCode, id),
                    RedisEnum.Key.ACCOUNT_ROLE.getCode(clientCode, id));
        }
    }
}
