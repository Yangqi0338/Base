package com.newzkl.platform.base.biz.account.domain.adapt.api;

import java.util.List;
import java.util.Map;

/**
 * 会员累计成交统计
 */
public interface MemberDealStatApi {

    /**
     * 按会员账号批量查询累计成交统计
     *
     * @param memberIdList 会员账号ID列表
     * @return 会员账号ID -> 累计成交笔数与金额, 无成交不落键
     */
    Map<Long, MemberDealStatVO> memberDealStats(List<Long> memberIdList);
}
