package com.newzkl.platform.base.biz.goods.application.goods.service.virtual.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.goods.application.goods.service.virtual.SeatPackageService;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.PurseAmountRes;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.goods.domain.virtual.repository.SeatPackageRepository;
import com.newzkl.platform.base.biz.goods.model.goods.entity.SeatPackageDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.virtual.SeatPackageQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.virtual.SeatPackageChannelRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 席位套餐查询服务实现
 *
 * @author muc_fang
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeatPackageServiceImpl implements SeatPackageService {

    private final SeatPackageRepository repository;
    private final PurseApi purseApi;
    private final DictApi dictApi;

    @Override
    public SeatPackageChannelRes seatPackageStoreVO(Long accountId) {
        SeatPackageChannelRes channelVO = new SeatPackageChannelRes();

        SeatPackageQuery seatPackagePageReq = new SeatPackageQuery();
        seatPackagePageReq.setState(CommonEnum.YesOrNo.YES);
        List<SeatPackageDTO> seatPackageList = repository.seatPackageList(seatPackagePageReq);
        channelVO.setSeatPackageList(seatPackageList);

        // 查询渠道商钱包席位
        AccountPurseRpcQuery accountPurseRpcQuery = new AccountPurseRpcQuery();
        accountPurseRpcQuery.setAccountId(accountId);
        accountPurseRpcQuery.setIdentity(AccountEnum.Identity.CHANNEL);
        accountPurseRpcQuery.setPurseType(PurseEnum.Type.GOODS_SEAT);

        List<PurseAmountRes> goodsSeatList = purseApi.queryPurse(accountPurseRpcQuery);
        if (CollUtil.isEmpty(goodsSeatList)) {
            log.warn("[goods][seat-package] 渠道商席位余额为空 accountId={}", accountId);
        }
        Money usedSeatNum = Money.sumBy(goodsSeatList, PurseAmountRes::getAmount);
        Money totalSeatNum = Money.sumBy(goodsSeatList, PurseAmountRes::getTotalAmount);
        // 已用席位 = 总量 - 可用量, 两者均为分
        channelVO.setUsedSeatNum(totalSeatNum.getCent() - usedSeatNum.getCent());
        channelVO.setTotalSeatNum(totalSeatNum.getCent());

        // 席位原价 / 最低购买数量 取自字典配置
        String channelConfigJson = dictApi.get(DictEnum.Key.CHANNEL_CONFIG.getCode());
        if (channelConfigJson == null || channelConfigJson.isBlank()) {
            log.warn("[goods][seat-package] 渠道配置字典为空 code={}", DictEnum.Key.CHANNEL_CONFIG.getCode());
        }
        ChannelConfigVO channelConfigVO = JSONUtil.toBean(channelConfigJson, ChannelConfigVO.class);
        channelVO.setSeatOriginalPrice(channelConfigVO.getSeatOriginalPrice());
        channelVO.setPurchaseMinimumNum(channelConfigVO.getPurchaseMinimumNum());
        log.debug("[goods][seat-package] 席位套餐查询完成 accountId={} packageCount={} totalSeat={} usedSeat={}",
                accountId, seatPackageList.size(), channelVO.getTotalSeatNum(), channelVO.getUsedSeatNum());
        return channelVO;
    }
}
