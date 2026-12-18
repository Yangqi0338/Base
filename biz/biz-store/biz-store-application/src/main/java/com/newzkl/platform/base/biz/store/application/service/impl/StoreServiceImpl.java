package com.newzkl.platform.base.biz.store.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.biz.store.domain.adapt.api.*;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreOrderInfo;
import com.newzkl.platform.base.biz.store.model.req.StoreOrderPayReq;
import com.newzkl.platform.base.biz.store.model.req.StoreOrderPayRes;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;

/**
 * 门店应用服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {

    private final StoreDomain storeDomain;
    private final StoreAccountDomain storeAccountDomain;
    private final ChannelApi channelApi;
    private final UserFollowApi userFollowApi;
    private final PayApi payApi;
    private final GoodsSeatApi goodsSeatApi;

    @Override
    public StoreRes store(Long storeId) {
        StoreDTO storeDTO = storeDomain.store(storeId);
        StoreRes storeVO = TransferUtils.transfer(storeDTO, StoreRes::new);
        if (storeVO != null) {
            storeVO.setFanNumber(userFollowApi.countFollower(storeId));
            // 门店销量取 BI 回写的历史累计真实销量, 从未产生已支付售出时返回 0
            storeVO.setStoreSaleNum(storeDTO == null || storeDTO.getTotalSellNum() == null
                    ? 0L : storeDTO.getTotalSellNum());
            storeVO.setTotalCustomers(storeAccountDomain.storeAccountCount(List.of(storeId))
                    .getOrDefault(storeId, 0));
            // 商品席位归渠道商账号所有, store.channelId 缺省时与 store.id 同值
            Long channelId = storeVO.getChannelId() != null ? storeVO.getChannelId() : storeId;
            GoodsSeatBalanceInfo seatInfo = goodsSeatApi.queryChannelGoodsSeat(channelId);
            storeVO.setGoodsSlot(seatInfo.getTotal());
            storeVO.setLeftGoodsSlot(seatInfo.getLeft());
        }
        return storeVO;
    }

    @Override
    public StoreRes storeByChannel(Long channelId) {
        StoreDTO storeDTO = storeDomain.getStoreByChannelId(channelId);
        // 查无门店返回 null, 保证调用方未开通判定 (Supplier 版 transfer 对 null 源会 new 空对象)
        if (storeDTO == null) {
            return null;
        }
        return TransferUtils.transfer(storeDTO, StoreRes::new);
    }

    @Override
    public StoreOrderPayRes orderPay(StoreOrderPayReq storeOrderPayReq) {
        PaymentEnum.PayType payType = storeOrderPayReq.getPayType();
        Long accountId = storeOrderPayReq.getAccountId();
        StoreOrderPayReq.StoreInfo storeInfo = storeOrderPayReq.getStoreInfo();

        // 是否有门店
        // 是否是用户或者渠道商
        List<Identity> identityList = SecurityUtils.getIdentityList();
        boolean isChannel = identityList.contains(Identity.CHANNEL);
        boolean isMember = identityList.contains(Identity.MEMBER);
        OrderPayReq orderPayReq = new OrderPayReq();
        if (isChannel || isMember) {
            CommonEnum.YesOrNo storePermission = channelApi.getStorePermission(accountId);
            // null 为历史渠道行默认值缺失, 保留身份判定的 isChannel; 仅 NO 明确进入可购买分支
            if (CommonEnum.YesOrNo.YES == storePermission) {
                ThrowsException.exception(BaseErrorCode.EXIST_DATA, "门店已开通");
            } else if (CommonEnum.YesOrNo.NO == storePermission) {
                isChannel = true;
            }
        }
        ThrowsException.isFalse(isChannel && !isMember, BaseErrorCode.OPERATE_FAIL, "未知的身份");

        ChannelConfigVO channelConfigVO = channelApi.getConfig();
        Money storePrice = channelConfigVO.getSystemPrice();

        // 微信支付宝支付
        StoreOrderInfo storeOrderInfo = BeanUtil.copyProperties(storeInfo, StoreOrderInfo.class);
        storeOrderInfo.setIsChannel(isChannel);


        orderPayReq.setConsumeType(EarningsEnum.ConsumeType.STORE);
        orderPayReq.setOrderAmount(storePrice);
        orderPayReq.setPayAmount(storePrice);
        orderPayReq.setOrderInfo(JSONUtil.toJsonStr(storeOrderInfo));
        orderPayReq.setGoodsInfo("数智门店购买");
        orderPayReq.setAccountId(accountId);
        orderPayReq.setAccountName(SecurityUtils.getUsername());
        orderPayReq.setPayType(payType);
        orderPayReq.setIdentity(isChannel ? Identity.CHANNEL : Identity.MEMBER);
        return payApi.orderPay(orderPayReq);
    }
}
