package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.GoodsSeatFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelGoodsSeatRpcReq;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Component;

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

    @Override
    public void subChannelGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey) {
        goodsSeatFacade.channelSubGoodsSeat(ChannelGoodsSeatRpcReq.of(user, channelId, num, joinRecordKey));
    }

    @Override
    public void addChannelGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey) {
        goodsSeatFacade.channelAddGoodsSeat(ChannelGoodsSeatRpcReq.of(user, channelId, num, joinRecordKey));
    }
}
