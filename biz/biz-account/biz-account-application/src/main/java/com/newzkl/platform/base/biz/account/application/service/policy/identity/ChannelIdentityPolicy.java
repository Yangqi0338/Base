package com.newzkl.platform.base.biz.account.application.service.policy.identity;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.account.domain.adapt.api.DeveloperApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.DeveloperInitReq;
import com.newzkl.platform.base.biz.account.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.FinanceConfigApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicy;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.ChannelRepository;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.model.auth.req.IdentityCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.req.AccountReq;
import com.newzkl.platform.base.biz.account.model.req.ChannelCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.req.IdentityRegisterRes;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.biz.account.model.vo.ChannelVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.TreeMap;

/**
 * 渠道商身份策略
 *
 * <p>渠道商注册时初始化来源市场及选品范围</p>
 *
 * @author muc_fang
 * @date
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChannelIdentityPolicy extends AbsIdentityPolicy {

    private final ChannelClientDomain channelDomain;
    private final ChannelRepository channelRepository;
    private final AccountRepository accountRepository;
    private final DictApi dictApi;
    private final FinanceConfigApi financeConfigApi;
    private final MarketApi marketApi;
    private final StoreApi storeApi;
    private final DeveloperApi developerApi;

    @Override
    public AccountEnum.Identity support() {
        return AccountEnum.Identity.CHANNEL;
    }

    @Override
    public IdentityRegisterRes register(IdentityCustomSaveReq customSaveReq) {
        Long accountId = customSaveReq.getId();
        Long marketSupplierId = customSaveReq.getMarketSupplierId();

        TreeMap<Integer, Double> platformConfig = dictApi.getChannelServiceFee();
        ChargeConfigChannelReq configReq = new ChargeConfigChannelReq();
        configReq.setChannelId(accountId);
        configReq.setPlatformConfig(platformConfig);
        if (marketSupplierId != null) {
            AccountVO supplier = accountRepository.account(AccountEnum.Client.SUPPLIER, marketSupplierId);
            boolean hasSupplierIdentity = supplier != null
                    && StrUtil.split(supplier.getIdentityList(), ',', true, true)
                            .contains(AccountEnum.Identity.SUPPLIER.getCodeStr());
            ThrowsException.isFalse(hasSupplierIdentity, BaseErrorCode.PARAM, "市场供应商不存在或不具备供应商身份");
            configReq.setPalletScope(ChannelEnum.PalletScope.BIND_MARKET);
        }
        financeConfigApi.saveChannelChargeConfig(configReq);

        ChannelCustomSaveReq channelCustomSaveReq = new ChannelCustomSaveReq();
        channelCustomSaveReq.setId(accountId);
        channelCustomSaveReq.setName(resolveChannelName(customSaveReq, accountId));
        channelCustomSaveReq.setCompanyInfo(JSONUtil.toJsonStr(customSaveReq.getCompanyInfo()));
        channelCustomSaveReq.setContactsName(customSaveReq.getContactsName());
        channelCustomSaveReq.setContactsWay(customSaveReq.getContactsWay());
        channelCustomSaveReq.setStoreName(customSaveReq.getStoreName());
        channelCustomSaveReq.setLicense(customSaveReq.getLicense());
        // 开户默认未购门店写 0 而非 NULL: 旧库默认 0, 前端/门店购买链路都按 YesOrNo 判定
        CommonEnum.YesOrNo storePermission = customSaveReq.getStorePermission() == null
                ? CommonEnum.YesOrNo.NO : customSaveReq.getStorePermission();
        channelCustomSaveReq.setStorePermission(storePermission);
        channelCustomSaveReq.setOpenId(customSaveReq.getOpenId());
        channelCustomSaveReq.setUnionId(customSaveReq.getUnionId());
        channelDomain.channelCustomSave(channelCustomSaveReq);
        if (marketSupplierId != null) {
            marketApi.bindChannelToSupplierMarkets(accountId, marketSupplierId);
        }
        if (storePermission == CommonEnum.YesOrNo.YES) {
            storeApi.openStore(accountId, null, channelCustomSaveReq.getStoreName(), null);
        }

        IdentityRegisterRes registerRes = new IdentityRegisterRes(null, accountId);
        // 开发者账号初始化仅首次注册执行, 复用注销账号覆盖注册时跳过
        if (customSaveReq.isRegisterOnce()) {
            String appId = String.valueOf(SnowflakeGenerator.getSnowflakeId());
            String secret = BizUtil.generateCode(32);
            DeveloperInitReq developerInitReq = new DeveloperInitReq();
            developerInitReq.setAccountId(accountId);
            developerInitReq.setAppId(appId);
            developerInitReq.setSecret(secret);
            developerApi.initDeveloper(developerInitReq);
            registerRes.setAppId(appId);
            registerRes.setSecret(secret);
        }
        return registerRes;
    }

    @Override
    public void delete(Long id) {
        // 移除渠道商身份: 删 channel 行
        channelRepository.channelDelete(Collections.singletonList(id));
    }

    /**
     * 解析渠道商名称 — 昵称 > 显式名称 > 账号昵称 > 登录账号 > 手机号
     *
     * <p>{@code /auth/register} 自助注册的 nickname 可空, 与 name 同为空时 channel.name 落 NULL,
     * 渠道商列表/下拉无名称可显示。末级回退读已落库的 account 行兜底</p>
     *
     * @param customSaveReq 身份初始化入参
     * @param accountId     渠道商账号ID
     * @return 渠道商名称, account 行缺失且入参均为空时为 null
     */
    private String resolveChannelName(IdentityCustomSaveReq customSaveReq, Long accountId) {
        String name = StrUtil.blankToDefault(customSaveReq.getNickname(), customSaveReq.getName());
        if (StrUtil.isNotBlank(name)) {
            return name;
        }
        AccountVO account = accountRepository.account(null, accountId);
        if (account == null) {
            return null;
        }
        return StrUtil.blankToDefault(account.getNickname(),
                StrUtil.blankToDefault(account.getUsername(), account.getPhone()));
    }

    /**
     * 账号昵称变更后同步渠道商名称
     *
     * <p>channel.name 是 account 昵称的冗余列, 改昵称走 {@code /user/account/accountEdit}
     * 只落 account 表, 不同步则渠道商列表/下拉仍显示旧名称。账号编辑还承载改密/改状态等
     * 局部更新, 昵称为空或账号ID缺失时跳过, 避免把 name 置空</p>
     *
     * @param req 账号编辑入参
     */
    @Override
    public void saveByAccount(AccountReq req) {
        if (req.getId() == null || StrUtil.isBlank(req.getNickname())) {
            return;
        }
        ChannelVO channel = new ChannelVO();
        channel.setId(req.getId());
        channel.setName(req.getNickname());
        channelRepository.channelEdit(channel);
    }
}
