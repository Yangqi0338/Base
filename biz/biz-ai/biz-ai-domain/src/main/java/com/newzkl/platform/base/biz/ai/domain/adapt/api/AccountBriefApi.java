package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.List;
import java.util.Map;

/**
 * 账号基础信息出站端口（biz-ai → biz-account）
 *
 * <p>端口落 domain {@code adapt/api}, 实现落 infrastructure {@code adapt/api} 调对端
 * {@code AccountFacade}, 单体/微服务可切换</p>
 */
public interface AccountBriefApi {

    /**
     * 批量查供应商账号名称
     *
     * @param accountIdList 账号 ID 列表
     * @return 账号 ID → 账号名称, 无命中账号不出现在 map 中
     */
    Map<Long, String> accountNameByIds(List<Long> accountIdList);
}
