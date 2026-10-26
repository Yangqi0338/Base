package com.newzkl.platform.base.biz.account.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.FinanceConfigApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.PurseAmountRes;
import com.newzkl.platform.base.biz.account.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.repository.ChannelRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.model.assembler.identity.ChannelAssembler;
import com.newzkl.platform.base.biz.account.model.dto.ChannelDTO;
import com.newzkl.platform.base.biz.account.model.dto.ChannelDropdownDTO;
import com.newzkl.platform.base.biz.account.model.req.*;
import com.newzkl.platform.base.biz.account.model.res.ChannelDropdownRes;
import com.newzkl.platform.base.biz.account.model.res.ChannelRes;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.biz.account.model.vo.ChannelMiniFinanceVO;
import com.newzkl.platform.base.biz.account.model.vo.ChannelVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.vo.EditColumnVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author muc_fang
 * @Description: 
 * @date 
 */
@Service
@RequiredArgsConstructor
public class ChannelClientDomainImpl extends IdentityAccountSupport implements ChannelClientDomain {

    private final ChannelRepository channelRepository;
    private final ChannelAssembler channelAssembler;
    private final AccountDomain accountDomain;
    private final ChannelApi channelApi;
    private final FinanceConfigApi financeConfigApi;
    private final PurseApi purseApi;
    private final StoreApi storeApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long channelCustomSave(ChannelCustomSaveReq customSaveReq) {
        ThrowsException.isTrue(customSaveReq.getId() == null, BaseErrorCode.PARAM, "账号ID不能为空");
        ChannelVO item = channelAssembler.customSaveReq2VO(customSaveReq);
        item.setIdentity(AccountEnum.Identity.CHANNEL);
        item.setState(ChannelEnum.State.APPLY);
        item.setAuditState(AuditEnum.State.SUCCESS);
        channelRepository.save(item);
        return item.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean channelEdit(ChannelReq channelReq) {
        ChannelVO current = channelReq.getId() == null ? null : channelRepository.channel(channelReq.getId());
        // username/headImg 已随建模迁到 account 表(channel 表建表脚本已 DROP 两列), 命中时先落账号侧
        if (StrUtil.isNotBlank(channelReq.getUsername()) || StrUtil.isNotBlank(channelReq.getHeadImg())) {
            // state 两侧同名不同义(渠道入驻状态 vs 账号启禁用), 放开会被 hutool 按名转枚举后抛异常, 故排除
            AccountReq accountReq = TransferUtils.transfer(channelReq, AccountReq::new,
                    (source, target) -> {
                        target.setHead(source.getHeadImg());
                        target.setIdentity(AccountEnum.Identity.CHANNEL);
                    },
                    CopyOptions.create().setIgnoreProperties("state"));
            accountDomain.accountEdit(accountReq);
        }
        Boolean saved = channelRepository.save(channelAssembler.req2VO(channelReq));
        if (Boolean.TRUE.equals(saved)) {
            this.openStoreOnGrant(current, channelReq);
        }
        return saved;
    }

    /**
     * 平台端把门店权限由否改为是时开通一间门店
     *
     * <p>只依据修改前后的 storePermission 判定, 不查门店数据; 原权限为否、本次为是,
     * 且操作端为平台端时才开通。渠道商端自助修改及无登录态的回调链路均不触发。</p>
     *
     * @param current    修改前渠道商, 不存在时为 null
     * @param channelReq 渠道商修改入参
     */
    private void openStoreOnGrant(ChannelVO current, ChannelReq channelReq) {
        if (current == null
                || current.getStorePermission() != CommonEnum.YesOrNo.NO
                || channelReq.getStorePermission() != CommonEnum.YesOrNo.YES
                || SecurityUtils.getClient() != AccountEnum.Client.ADMIN) {
            return;
        }
        String storeName = StrUtil.blankToDefault(channelReq.getStoreName(), current.getStoreName());
        storeApi.openStore(channelReq.getId(), null, storeName, null);
    }

    @Override
    public int channelDelete(List<Long> channelIdList) {
        return channelRepository.channelDelete(channelIdList);
    }

    @Override
    public void channelEdit(List<EditColumnVO> editColumnList, Long id) {
        ChannelQuery query = new ChannelQuery();
        query.setId(id);
        channelRepository.channelEdit(editColumnList, query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean bindChannelWx(Long accountId, String openId, String unionId) {
        if (accountId == null) {
            return false;
        }
        ChannelVO item = new ChannelVO();
        item.setId(accountId);
        item.setOpenId(openId);
        item.setUnionId(unionId);
        return channelRepository.channelEdit(item) > 0;
    }

    @Override
    public ChannelDTO channelBase(Long channelId) {
        return channelAssembler.vo2DTO(this.loadChannel(channelId));
    }

    @Override
    public ChannelRes channel(Long channelId) {
        ChannelRes res = channelAssembler.vo2Res(this.loadChannel(channelId));
        // 副数据: 账号侧展示字段。channelId 同时是账号ID, 账号缺失时 accountDomain 内部抛 NO_EXIST
        AccountVO account = accountDomain.account(AccountEnum.Client.CHANNEL, channelId);
        res.setUsername(account.getUsername());
        res.setRealName(account.getRealName());
        res.setNickname(account.getNickname());
        res.setHead(account.getHead());
        res.setPhone(account.getPhone());
        res.setYqm(account.getYqm());
        res.setAccountState(account.getState());
        res.setLastLoginTime(account.getLastLoginTime());
        res.setTripartiteAccountPermission(account.getTripartiteAccountPermission());
        return res;
    }

    /**
     * 取渠道商主数据行
     *
     * @param channelId 渠道商账号ID
     * @return 渠道商视图
     */
    private ChannelVO loadChannel(Long channelId) {
        ChannelVO channel = channelRepository.channel(channelId);
        ThrowsException.isTrue(channel == null, AccountErrorCode.NO_EXIST);
        return channel;
    }

    @Override
    public Page<ChannelVO> channelPageList(ChannelQuery channelQuery) {
        IdentityAccountQuery identityAccountQuery = channelAssembler.query2IdentityQuery(channelQuery);
        List<Long> accountIdList = this.findIdByQuery(AccountEnum.Client.CHANNEL, identityAccountQuery);
        CollUtil.addAll(accountIdList, channelQuery.getIdList());
        channelQuery.setIdList(accountIdList);
        Page<ChannelVO> channelPage = channelRepository.pageList(channelQuery);
        this.fillAccountFields(channelPage.getRecords());
        return channelPage;
    }

    /**
     * 回填账号侧展示字段
     *
     * <p>username/headImg 随建模迁到 account 表(channel 表建表脚本已 DROP 两列), channel 行查不出,
     * 按渠道商ID(即账号ID)批量补齐, 跨表组装按方言上移 domain 编排。</p>
     *
     * @param channels 本页渠道商行
     */
    private void fillAccountFields(List<ChannelVO> channels) {
        if (CollUtil.isEmpty(channels)) {
            return;
        }
        AccountQuery accountQuery = new AccountQuery();
        accountQuery.setIdList(CollUtil.map(channels, ChannelVO::getId, true));
        Map<Long, AccountVO> accountMap = new HashMap<>();
        for (AccountVO account : accountDomain.accountList(accountQuery)) {
            accountMap.put(account.getId(), account);
        }
        channels.forEach(channel -> {
            AccountVO account = accountMap.get(channel.getId());
            if (account != null) {
                channel.setUsername(account.getUsername());
                channel.setHeadImg(account.getHead());
            }
        });
    }

    @Override
    public ChannelMiniFinanceVO channelMiniFinanceVO(BIOperatorQuery query) {
        Long accountId = query.getAccountId();
//        BIEnum.Dimension dimension = query.getDimension();
//        if (dimension == null) {
//            ThrowsException.exception(BaseErrorCode.PARAM, "获取不到维度");
//        }

        ChannelMiniFinanceVO miniFinanceVO = new ChannelMiniFinanceVO();
        miniFinanceVO.setAccountId(accountId);
//        miniFinanceVO.setDimension(dimension.getValue());

        ChannelNowServiceFeeRes channelNowServiceFeeRes = financeConfigApi.queryChannelNowServiceFee(accountId);
        miniFinanceVO.setServiceRatio(channelNowServiceFeeRes.getPlatformNowValue());

        AccountPurseRpcQuery accountPurseRpcQuery = new AccountPurseRpcQuery();
        accountPurseRpcQuery.setAccountId(accountId);
        accountPurseRpcQuery.setIdentity(AccountEnum.Identity.CHANNEL);
        accountPurseRpcQuery.setPurseType(PurseEnum.Type.GOODS_INCOME);

        PurseAmountRes purseAmountRes = purseApi.queryPurse(accountPurseRpcQuery);

        miniFinanceVO.setIncomeAmount(purseAmountRes.getAmount());
        // 收益减去扣减金额为利润结算
        miniFinanceVO.setProfitSettleAmount(miniFinanceVO.getIncomeAmount());
        return miniFinanceVO;
    }

    /**
     * 渠道商筛选下拉
     *
     * <p>identityList 拆串后只保留渠道商身份, 多身份账号按身份展开成多行;
     * 非 identity code 的片段与重复 (账号, 身份) 行跳过</p>
     */
    @Override
    public List<ChannelDropdownRes> channelDropdown(String name) {
        List<ChannelDropdownDTO> dtoList = channelRepository.listDropdown(name);
        List<ChannelDropdownRes> resList = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();
        for (ChannelDropdownDTO dto : dtoList) {
            for (String code : StrUtil.splitTrim(dto.getIdentityList(), ',')) {
                if (!NumberUtil.isLong(code)) {
                    continue;
                }
                AccountEnum.Identity identity = AccountEnum.Identity.getByCode(Long.valueOf(code));
                if (identity != AccountEnum.Identity.CHANNEL && identity != AccountEnum.Identity.MMT_CHANNEL) {
                    continue;
                }
                String key = dto.getId() + ":" + identity;
                if (!seenKeys.add(key)) {
                    continue;
                }
                ChannelDropdownRes res = new ChannelDropdownRes();
                res.setId(dto.getId());
                res.setClient(dto.getClient());
                res.setIdentity(identity);
                res.setName(dto.getName());
                resList.add(res);
            }
        }
        return resList;
    }
}
