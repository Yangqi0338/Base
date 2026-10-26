package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.GoodsSeatFacade;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelGoodsSeatRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatBalanceInfo;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@link GoodsSeatApi} 的跨域实现
 *
 * <p>经 {@code GoodsSeatFacade} 调 biz-finance 的商品位能力。Base 当前为单体,
 * facade 实现与本类同上下文, 直接按接口注入即可; 将来拆服务时改为远程 consumer, 本类与领域层零改动。</p>
 *
 * @author KC
 */
@Component("storeGoodsSeatApi")
public class GoodsSeatApiImpl implements GoodsSeatApi {

    @RpcReference
    private GoodsSeatFacade goodsSeatFacade;

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public void subChannelGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey) {
        goodsSeatFacade.channelSubGoodsSeat(ChannelGoodsSeatRpcReq.of(user, channelId, num, joinRecordKey));
    }

    @Override
    public void addChannelGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey) {
        goodsSeatFacade.channelAddGoodsSeat(ChannelGoodsSeatRpcReq.of(user, channelId, num, joinRecordKey));
    }

    /**
     * 查渠道商 GOODS_SEAT 钱包账户: amount 为剩余席位, total_amount 为累计入账席位
     *
     * <p>商品位 1 分 = 1 席, 直接取分值为个数; 多行求和兜住历史重复开户</p>
     *
     * @param channelId 渠道商账号ID
     * @return 席位快照, 恒非 null
     */
    @Override
    public GoodsSeatBalanceInfo queryChannelGoodsSeat(Long channelId) {
        GoodsSeatBalanceInfo info = new GoodsSeatBalanceInfo();
        long total = 0L;
        long left = 0L;
        if (channelId != null) {
            AccountPurseRpcQuery query = new AccountPurseRpcQuery();
            query.setAccountId(channelId);
            query.setIdentity(AccountEnum.Identity.CHANNEL);
            query.setPurseType(PurseEnum.Type.GOODS_SEAT);
            List<PurseBalanceRpcVO> purseList = purseFacade.queryAccountPurse(query);
            for (PurseBalanceRpcVO purse : purseList) {
                if (purse.getAmount() != null) {
                    left += purse.getAmount().getCent();
                }
                if (purse.getTotalAmount() != null) {
                    total += purse.getTotalAmount().getCent();
                }
            }
        }
        info.setTotal(Math.toIntExact(total));
        info.setLeft(Math.toIntExact(left));
        return info;
    }
}
