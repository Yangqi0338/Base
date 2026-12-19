package com.newzkl.platform.base.biz.order.facade.model.order;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 会员累计成交统计查询入参
 */
@Data
public class MemberDealStatRpcQuery implements Serializable {

    /**
     * 会员账号ID列表
     */
    private List<Long> memberIdList;

    /**
     * 按会员账号ID列表构造
     *
     * @param memberIdList 会员账号ID列表
     * @return 查询入参
     */
    public static MemberDealStatRpcQuery of(List<Long> memberIdList) {
        MemberDealStatRpcQuery query = new MemberDealStatRpcQuery();
        query.setMemberIdList(memberIdList);
        return query;
    }
}
