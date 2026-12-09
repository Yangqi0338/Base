package com.newzkl.platform.base.biz.account.domain.policy;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 账号身份策略注册与查找
 *
 * @author fang
 */
@Component
public class AbsIdentityPolicySupport implements InitializingBean, ApplicationContextAware {

    private static volatile Map<AccountEnum.Identity, AbsIdentityPolicy> policies = Map.of();

    private ApplicationContext appContext;

    /**
     * 根据身份编码获取策略
     *
     * @param identityCode 账号身份编码
     * @return 已注册的身份策略
     */
    public static AbsIdentityPolicy getPolicy(Long identityCode) {
        return getPolicy(AccountEnum.Identity.getByCode(identityCode));
    }

    /**
     * 获取指定身份的策略
     *
     * @param identity 账号身份
     * @return 已注册的身份策略
     */
    public static AbsIdentityPolicy getPolicy(AccountEnum.Identity identity) {
        ThrowsException.isNull(identity, AccountErrorCode.NO_ROLE, AccountErrorCode.NO_ROLE.getMessage());
        AbsIdentityPolicy policy = policies.get(identity);
        if (policy == null) {
            return ThrowsException.exception(AccountErrorCode.NOT_AVAIL_ROLE.getCode(),
                    "未配置" + identity.getValue() + "的身份策略");
        }
        return policy;
    }

    @Override
    public void afterPropertiesSet() {
        policies = appContext.getBeansOfType(AbsIdentityPolicy.class).values().stream()
                .collect(Collectors.toUnmodifiableMap(AbsIdentityPolicy::support, Function.identity()));
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        appContext = applicationContext;
    }
}