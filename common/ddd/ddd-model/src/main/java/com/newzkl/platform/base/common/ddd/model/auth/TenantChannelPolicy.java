package com.newzkl.platform.base.common.ddd.model.auth;

/** P 侧按目标渠道账号识别租户，未装配租户能力的系统仅有内部渠道。 */
@FunctionalInterface
public interface TenantChannelPolicy {
    boolean isTenantChannel(Long channelId);
}
