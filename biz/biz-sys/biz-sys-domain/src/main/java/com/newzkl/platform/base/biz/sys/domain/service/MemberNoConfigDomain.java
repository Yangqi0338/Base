package com.newzkl.platform.base.biz.sys.domain.service;

import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig;

/** 会员靓号配置领域服务。 */
public interface MemberNoConfigDomain {
    /**
     * @return 当前开关、靓号概率和规则列表，未配置时默认关闭
     */
    MemberNoConfig get();

    /**
     * 保存会员靓号配置。
     *
     * @param config 完整配置，规则列表整体替换
     */
    void save(MemberNoConfig config);
}
