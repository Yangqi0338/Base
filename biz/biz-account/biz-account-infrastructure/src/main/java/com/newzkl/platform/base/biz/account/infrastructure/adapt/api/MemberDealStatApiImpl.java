package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatVO;
import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.MemberDealStatRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.order.MemberDealStatRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 会员累计成交统计端口实现
 */
@Service("accountMemberDealStatApi")
public class MemberDealStatApiImpl implements MemberDealStatApi {

    @RpcReference
    private OrderFacade orderFacade;

    @Override
    public Map<Long, MemberDealStatVO> memberDealStats(List<Long> memberIdList) {
        if (CollUtil.isEmpty(memberIdList)) {
            return Collections.emptyMap();
        }
        List<MemberDealStatRpcVO> statList = orderFacade.memberDealStats(MemberDealStatRpcQuery.of(memberIdList));
        if (CollUtil.isEmpty(statList)) {
            return Collections.emptyMap();
        }
        Map<Long, MemberDealStatVO> result = new HashMap<>();
        for (MemberDealStatRpcVO stat : statList) {
            if (stat == null || stat.getMemberId() == null) {
                continue;
            }
            MemberDealStatVO vo = new MemberDealStatVO();
            vo.setCountDealNumber(stat.getCountDealNumber());
            vo.setCountDealAmount(stat.getCountDealAmount());
            result.put(stat.getMemberId(), vo);
        }
        return result;
    }
}
