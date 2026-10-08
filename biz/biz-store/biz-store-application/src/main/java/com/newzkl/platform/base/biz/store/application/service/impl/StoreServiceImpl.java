package com.newzkl.platform.base.biz.store.application.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.biz.store.domain.adapt.api.*;
import com.newzkl.platform.base.biz.store.domain.adapt.spi.StoreStyleSpi;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.store.entity.ChannelVO;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreOrderInfo;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreStyleInfo;
import com.newzkl.platform.base.biz.store.model.store.req.StoreOrderPayReq;
import com.newzkl.platform.base.biz.store.model.store.req.StoreOrderPayRes;
import com.newzkl.platform.base.biz.store.model.store.res.StoreRes;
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
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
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
    private final ChannelApi channelApi;
    private final UserFollowApi userFollowApi;
    private final DistributionApi distributionApi;
    private final PayApi payApi;
    private final ObjectProvider<StoreStyleSpi> storeStyleSpi;

    @Override
    public StoreRes store(Long storeId) {
        StoreRes storeVO = TransferUtils.transfer(storeDomain.store(storeId), StoreRes::new);
        if (storeVO != null) {
            BizUtil.doProvider(storeStyleSpi, (spi)-> {
                StoreStyleInfo storeStyle = spi.selectByCode(storeVO.getStyleCode());
                storeVO.setStyleInfo(TransferUtils.transfer(storeStyle, StoreStyleInfo.class));
            });
            storeVO.setFanNumber(userFollowApi.countFollower(storeId));
            storeVO.setStoreSaleNum(distributionApi.getStoreTotalSellNum(storeId));
        }
        return storeVO;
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
            ChannelVO channelVO = channelApi.detail(accountId);
            if (channelVO == null) {
                isChannel = false;
            } else if (CommonEnum.YesOrNo.YES == channelVO.getStorePermission()) {
                throw new PlatformException(BaseErrorCode.EXIST_DATA, "门店已开通");
            }else {
                isChannel = true;
            }
        }
        if (!isChannel && !isMember) {
            throw new PlatformException(BaseErrorCode.OPERATE_FAIL, "未知的身份");
        }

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
