package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountTripartitePurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.BankCardBindReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.BankCardCommitInfoExt;
import com.newzkl.platform.base.biz.finance.model.purse.vo.BankCardVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * @author niu
 * @description:
 * @date 2023/12/20 14:32
 */
@Service
@RequiredArgsConstructor
public class TripartitePurseDomainImpl implements TripartitePurseDomain {

    private final AccountPurseRepository accountPurseRepository;

    @Override
    public void addAccountTripartitePurse(AccountTripartitePurseVO accountTripartitePurse) {
        accountPurseRepository.addAccountTripartitePurse(accountTripartitePurse);
    }

    @Override
    public void bindBankCard(BankCardBindReq req, Long accountId) {
        AccountTripartitePurseQuery existQuery = new AccountTripartitePurseQuery();
        existQuery.setAccountId(accountId);
        existQuery.setDataType(PurseEnum.TripartitePurseDataType.BANK_CARD);
        // 首张绑卡自动设为默认卡, 提现页始终有默认选中项; 并发绑两卡可能双默认, 下次设置默认自愈
        boolean firstCard = accountPurseRepository.queryAccountTripartitePurseList(existQuery).isEmpty();

        BankCardCommitInfoExt commitInfo = new BankCardCommitInfoExt();
        commitInfo.setCardNo(req.getCardNo());
        commitInfo.setBankName(req.getBankName());
        commitInfo.setCardMobile(req.getCardMobile());

        AccountTripartitePurseVO accountTripartitePurse = new AccountTripartitePurseVO();
        accountTripartitePurse.setAccountId(accountId);
        accountTripartitePurse.setDataType(PurseEnum.TripartitePurseDataType.BANK_CARD);
        accountTripartitePurse.setUserStatus(PurseEnum.TripartitePurchaseStatus.NORMAL);
        accountTripartitePurse.setBankNo(req.getCardNo());
        accountTripartitePurse.setBankName(req.getBankName());
        accountTripartitePurse.setIsDefault(firstCard ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO);
        accountTripartitePurse.setCommitInfo(JSONUtil.toJsonStr(commitInfo));
        accountPurseRepository.addAccountTripartitePurse(accountTripartitePurse);
    }

    @Override
    public List<BankCardVO> queryBankCardList(Long accountId) {
        AccountTripartitePurseQuery query = new AccountTripartitePurseQuery();
        query.setAccountId(accountId);
        query.setDataType(PurseEnum.TripartitePurseDataType.BANK_CARD);
        List<AccountTripartitePurseVO> purseList = accountPurseRepository.queryAccountTripartitePurseList(query);
        if (purseList.isEmpty()) {
            return new ArrayList<>();
        }
        return TransferUtils.transfers(purseList, purse -> {
            BankCardVO bankCard = new BankCardVO();
            bankCard.setBankName(purse.getBankName());
            bankCard.setCreateTime(purse.getCreateTime());
            bankCard.setIsDefault(CommonEnum.YesOrNo.YES == purse.getIsDefault());
            // 卡号/预留手机号存于 commit_info, 解析失败字段留空不抛
            BankCardCommitInfoExt commitInfo = TransferUtils.transfer(purse.getCommitInfo(), BankCardCommitInfoExt::new);
            if (commitInfo != null) {
                bankCard.setCardNo(commitInfo.getCardNo());
                bankCard.setCardMobile(commitInfo.getCardMobile());
            }
            return bankCard;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultBankCard(String cardNo, Long accountId) {
        accountPurseRepository.clearBankCardDefault(accountId);
        int marked = accountPurseRepository.markBankCardDefault(accountId, cardNo);
        // 命中 0 行 = 卡不存在或已解绑, 抛错回滚清除动作, 防止旧默认被清而新卡未标上的中间态落库
        ThrowsException.isTrue(marked < 1, BaseErrorCode.CUSTOM, StrUtil.format(
                "银行卡不存在或已解绑, accountId={}, cardNo={}", accountId, cardNo));
    }

    @Override
    public AccountTripartitePurseVO queryOpenAccount(Long accountId) {
        AccountTripartitePurseQuery query = new AccountTripartitePurseQuery();
        query.setAccountId(accountId);
        query.setDataType(PurseEnum.TripartitePurseDataType.HUI_FU);
        return CollUtil.getFirst(accountPurseRepository.queryAccountTripartitePurseList(query));
    }

    @Override
    public AccountTripartitePurseVO detail(Long accountId) {
        return accountPurseRepository.queryAccountTripartitePurse(accountId);
    }

    @Override
    public Page<AccountTripartitePurseVO> queryPage(AccountTripartitePurseQuery query) {
        return accountPurseRepository.queryAccountTripartitePursePage(query);
    }
}
