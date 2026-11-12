package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.TripartitePurseService;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.model.pay.vo.CommitInfoExt;
import com.newzkl.platform.base.biz.finance.model.purse.req.EntUserApplyAccountReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.UserApplyAccountReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.huifu.*;
import com.newzkl.platform.base.biz.finance.model.purse.res.EntUserApplyAccountRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.UserApplyAccountRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.huifu.AccountBindSyncRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.huifu.OpenAccountRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.ThirdPartyPurseExt;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * 汇付三方钱包处理编排实现
 *
 * @author kc
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class HuiFuTripartitePurseServiceImpl implements TripartitePurseService {

    private final TripartitePurseDomain tripartitePurseDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EntUserApplyAccountRes addEntAccountTripartitePurse(EntUserApplyAccountReq command) {
        if (!(command instanceof HuiFuEntUserApplyAccountReq saveCommand)) {
            throw new BusinessException(BaseErrorCode.NOT_SERVICE);
        }

        String huifuId = saveCommand.getHuifuId();
        Long accountId = SecurityUtils.getAccountId();

        // 转化为汇付的开户请求
        HuiFuEntUserOpenAccountReq accountReq = saveCommand.getAccountReq();
        accountReq.setHuifuId(huifuId);

        // 开户
        OpenAccountRes openAccountRes = HuiFuMethod.entOpenAccount(accountReq);
        if (!openAccountRes.isSuccess()) {
            throw new PlatformException(openAccountRes.getRespCode(), openAccountRes.getRespDesc());
        }

        // 开户成功才能绑卡
        huifuId = openAccountRes.getHuifuId();
        HuiFuBindCardReq cardReq = saveCommand.getCardReq();
        cardReq.setHuifuId(huifuId);
        cardReq.setCertNo(accountReq.getLegalCertNo());
        cardReq.setCertBeginDate(accountReq.getLegalCertBeginDate());
        cardReq.setCertEndDate(accountReq.getLegalCertEndDate());
        cardReq.setCertValidType(accountReq.getLegalCertValidType());

        // 绑卡
        AccountBindSyncRes syncRes = HuiFuMethod.userBindCard(cardReq);

        if (!syncRes.isSuccess()) {
            throw new PlatformException(BaseErrorCode.PARAM_JSON.getCode(), syncRes.getRespDesc());
        }

        String tokenNo = syncRes.getTokenNo();
        String applyNo = syncRes.getApplyNo();
        // 这里是汇付客户id,非平台id
        huifuId = syncRes.getHuifuId();

        // 将两次请求返回的信息封装到commitInfo
        CommitInfoExt commitInfoExt = new CommitInfoExt();
        TransferUtils.transfer(saveCommand.getInfoExt(), commitInfoExt);

        commitInfoExt.setBindCardCashSeqId(tokenNo);
        commitInfoExt.setHuifuId(huifuId);

        saveCommand.setInfoExt(commitInfoExt);

        // 影像资料单独落 purse_ext, 摘出后 commit_info 不重复存一份
        ThirdPartyPurseExt thirdPartyPurseExt = saveCommand.getThirdPartyPurseExt();
        saveCommand.setThirdPartyPurseExt(null);

        // 新增三方账号信息
        AccountTripartitePurseVO tripartitePurseVO = this.buildCommonTripartitePurse(huifuId, accountId, cardReq.getCardNo(), syncRes.isSuccess());
        tripartitePurseVO.setAccountName(accountReq.getEntName());
        tripartitePurseVO.setThirdPartyPurseExt(thirdPartyPurseExt);
        tripartitePurseVO.setCommitInfo(JSONUtil.toJsonStr(saveCommand));
        tripartitePurseVO.setOidApplySeqNo(applyNo);

        tripartitePurseDomain.addAccountTripartitePurse(tripartitePurseVO);

        // TODO
        EntUserApplyAccountRes entUserApplyAccountResult = new EntUserApplyAccountRes();

        return entUserApplyAccountResult;
    }

    @Override
    public UserApplyAccountRes addAccountTripartitePurse(UserApplyAccountReq command) {
        if (!(command instanceof HuiFuUserApplyAccountReq saveCommand)) {
            throw new BusinessException(BaseErrorCode.NOT_SERVICE);
        }

        String huifuId = saveCommand.getHuifuId();
        Long accountId = SecurityUtils.getAccountId();

        // 转化为汇付的开户请求
        HuiFuUserOpenAccountReq accountReq = saveCommand.getAccountReq();
        accountReq.setHuifuId(huifuId);

        // 开户
        OpenAccountRes openAccountRes = HuiFuMethod.userOpenAccount(accountReq);
        if (!openAccountRes.isSuccess()) {
            throw new PlatformException(BaseErrorCode.PARAM_JSON.getCode(), openAccountRes.getRespDesc());
        }

        huifuId = openAccountRes.getHuifuId();
        HuiFuBindCardReq cardReq = saveCommand.getCardReq();
        cardReq.setHuifuId(huifuId);
        cardReq.setCertNo(accountReq.getCertNo());
        cardReq.setCertBeginDate(accountReq.getCertBeginDate());
        cardReq.setCertEndDate(accountReq.getCertEndDate());
        cardReq.setCertValidType(accountReq.getCertValidType());

        // 绑卡
        AccountBindSyncRes syncRes = HuiFuMethod.userBindCard(cardReq);

        if (!syncRes.isSuccess()) {
            throw new PlatformException(BaseErrorCode.PARAM_JSON.getCode(), syncRes.getRespDesc());
        }

        String tokenNo = syncRes.getTokenNo();
        String applyNo = syncRes.getApplyNo();
        // 这里是汇付客户id,非平台id
        huifuId = syncRes.getHuifuId();

        // 将两次请求返回的信息封装到commitInfo
        CommitInfoExt commitInfoExt = new CommitInfoExt();
        TransferUtils.transfer(saveCommand.getInfoExt(), commitInfoExt);

        commitInfoExt.setBindCardCashSeqId(tokenNo);
        commitInfoExt.setHuifuId(huifuId);

        saveCommand.setInfoExt(commitInfoExt);

        // 影像资料单独落 purse_ext, 摘出后 commit_info 不重复存一份
        ThirdPartyPurseExt thirdPartyPurseExt = saveCommand.getThirdPartyPurseExt();
        saveCommand.setThirdPartyPurseExt(null);

        // 新增三方账号信息
        AccountTripartitePurseVO tripartitePurseVO = buildCommonTripartitePurse(huifuId, accountId, cardReq.getCardNo(), syncRes.isSuccess());
        tripartitePurseVO.setAccountName(accountReq.getName());
        tripartitePurseVO.setThirdPartyPurseExt(thirdPartyPurseExt);
        tripartitePurseVO.setCommitInfo(JSONUtil.toJsonStr(saveCommand));
        tripartitePurseVO.setOidApplySeqNo(applyNo);

        tripartitePurseDomain.addAccountTripartitePurse(tripartitePurseVO);

        // TODO
        UserApplyAccountRes userApplyAccountResult = new UserApplyAccountRes();

        return userApplyAccountResult;
    }

    private AccountTripartitePurseVO buildCommonTripartitePurse(String oidUserNo, Long accountId, String bankNo, boolean isAllDone) {
        AccountTripartitePurseVO tripartitePurseVO = new AccountTripartitePurseVO();
        tripartitePurseVO.setAccountId(accountId);
        tripartitePurseVO.setOidUserNo(oidUserNo);
        // 绑卡异步，所以这里是绑卡同步中. 有可能直接成功,就直接修改为正常状态
        tripartitePurseVO.setUserStatus(isAllDone ? PurseEnum.TripartitePurchaseStatus.NORMAL : PurseEnum.TripartitePurchaseStatus.BIND_SYNC);
        tripartitePurseVO.setAmount(Money.ZERO);
        tripartitePurseVO.setAccountType(PurseEnum.TripartitePurchasePlatform.HUI_FU);
        tripartitePurseVO.setBankNo(bankNo);
        return tripartitePurseVO;
    }
}
