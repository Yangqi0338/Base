package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import java.util.List;
import java.util.Map;

/**
 * 账号基础信息出站端口(biz-goods → biz-account)
 *
 * <p>按 biz 间调用规范: 端口落 domain {@code adapt/api}, 实现落 infrastructure
 * {@code adapt/api} 调对端 {@code AccountFacade}, 单体/微服务可切换</p>
 *
 * @author guozr
 */
public interface AccountBriefApi {

    /**
     * 批量查账号名称
     *
     * @param accountIdList 账号ID列表
     * @return 账号ID → 账号名称(nickname), 无命中账号不出现在 map 中
     */
    Map<Long, String> accountNameByIds(List<Long> accountIdList);
}
