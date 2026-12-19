package com.newzkl.platform.base.biz.account.domain.service.impl;

// TODO[infra-auth satoken]: import cn.dev33.satoken.stp.StpUtil; (登出属 auth 基础设施)

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.account.domain.adapt.api.AccountEventApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatVO;
import com.newzkl.platform.base.biz.account.domain.adapt.api.SmsApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreBriefVO;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicy;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicySupport;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.model.assembler.AccountAssembler;
import com.newzkl.platform.base.biz.account.model.assembler.identity.MemberAssembler;
import com.newzkl.platform.base.biz.account.model.dto.MemberDTO;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.req.AccountReq;
import com.newzkl.platform.base.biz.account.model.req.CancelMemberReq;
import com.newzkl.platform.base.biz.account.model.req.MemberReq;
import com.newzkl.platform.base.biz.account.model.res.MemberRes;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.enums.SmsEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.EditColumnVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * @author muc_fang
 * @Description: 
 * @date 
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class UserClientDomainImpl implements UserClientDomain {

    private final MemberRepository memberRepository;
    private final AccountRepository accountRepository;

    private final AccountAssembler accountAssembler;
    private final MemberAssembler memberAssembler;

    private final AccountDomain accountDomain;
    private final SmsApi smsApi;
    private final StoreApi storeApi;
    private final MemberDealStatApi memberDealStatApi;
    private final AccountEventApi accountEventApi;

    @Override
    public Long memberSave(MemberReq memberCommand) {
        MemberVO item = TransferUtils.transfer(memberCommand, MemberVO::new,
                (c, v) -> v.setResidence(joinResidence(c)));
//        item.init();
//        item.setPid(memberCommand.getInviteId());
        Long memberId = memberRepository.memberSave(item);
        // 门店新增会员 → 会员数据集免费存证 (发送失败不阻断注册)
        try {
            accountEventApi.publishMemberDatasetRegister(memberId, LocalDateTime.now());
        } catch (Exception e) {
            log.warn("会员数据集注册事件投递失败, memberId : {}", memberId, e);
        }
        return memberId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int memberEdit(Long id, MemberReq memberCommand) {
        // nickname / head 已随建模收敛到 account 表(member 表无该两列), 命中时先落账号侧
        if (StrUtil.isNotBlank(memberCommand.getNickname()) || StrUtil.isNotBlank(memberCommand.getHead())) {
            AccountReq accountReq = TransferUtils.transfer(memberCommand, AccountReq::new,
                    (source, target) -> {
                        target.setId(id);
                        target.setIdentity(AccountEnum.Identity.MEMBER);
                    });
            accountDomain.accountEdit(accountReq);
        }
        MemberVO item = TransferUtils.transfer(memberCommand, MemberVO::new, (c, v) -> {
            v.setId(id);
            v.setResidence(joinResidence(c));
        });
        int updated = memberRepository.memberEdit(item);
        // 会员档案更新 → 会员数据集免费存证 (发送失败不阻断编辑)
        if (updated > 0) {
            try {
                accountEventApi.publishMemberDatasetUpdate(id, LocalDateTime.now());
            } catch (Exception e) {
                log.warn("会员数据集更新事件投递失败, memberId : {}", id, e);
            }
        }
        return updated;
    }

    @Override
    public int memberDelete(List<Long> memberIdList) {
        return memberRepository.memberDelete(memberIdList);
    }

    @Override
    public void memberEdit(List<EditColumnVO> editColumnList, Long id) {
        memberRepository.memberEdit(editColumnList, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean bindMemberWx(Long accountId, String openId, String unionId) {
        if (accountId == null) {
            return false;
        }
        MemberVO item = new MemberVO();
        item.setId(accountId);
        item.setOpenId(openId);
        item.setUnionId(unionId);
        return memberRepository.memberEdit(item) > 0;
    }

    @Override
    public MemberVO member(Long memberId) {
        return memberRepository.member(memberId);
    }

    @Override
    public MemberDTO memberBase(Long memberId) {
        return memberAssembler.vo2DTO(this.loadMember(memberId));
    }

    @Override
    public MemberRes memberDetail(Long memberId) {
        MemberRes res = memberAssembler.vo2Res(this.loadMember(memberId));
        // 副数据: 账号侧展示字段。memberId 同时是账号ID, 账号缺失时 accountDomain 内部抛 NO_EXIST
        AccountVO account = accountDomain.account(AccountEnum.Client.USER, memberId);
        res.setUsername(account.getUsername());
        res.setRealName(account.getRealName());
        res.setNickname(account.getNickname());
        res.setHead(account.getHead());
        res.setPhone(account.getPhone());
        res.setYqm(account.getYqm());
        res.setAccountState(account.getState());
        res.setLastLoginTime(account.getLastLoginTime());
        res.setInviteId(account.getInviteAccountId());
        // 副数据: 默认关联门店(标签取默认门店), 无关联时字段为空
        StoreBriefVO store = storeApi.storeBriefByAccountIds(List.of(memberId)).get(memberId);
        if (store != null) {
            res.setStoreId(store.getId());
            res.setStoreName(store.getName());
        }
        // 副数据: 累计成交统计, 无成交记录时按 0 返回
        MemberDealStatVO dealStat = memberDealStatApi.memberDealStats(List.of(memberId)).get(memberId);
        res.setCountDealNumber(dealStat == null || dealStat.getCountDealNumber() == null
                ? 0 : dealStat.getCountDealNumber());
        res.setCountDealAmount(dealStat == null || dealStat.getCountDealAmount() == null
                ? Money.ZERO : dealStat.getCountDealAmount());
        return res;
    }

    @Override
    public void cancelAccount(Long accountId, CancelMemberReq req) {
        log.info("注销账号， 入参: {}", req);
        AccountQuery accountQuery = new AccountQuery();
        accountQuery.setClient(AccountEnum.Client.USER);
        accountQuery.setId(accountId);
        AccountVO account = accountRepository.account(accountQuery);
        if (Objects.isNull(account)) {
            log.error("注销用户失败：用户不存在，accountId: {}", accountId);
            ThrowsException.exception(AccountErrorCode.PARAM_ERROR, "用户不存在");
        }

        smsApi.imDel(account.getPhone(), req.getCode());

        account.setState(AccountEnum.State.DESTROY);
        account.setCancelTime(LocalDateTime.now());
        accountRepository.accountEdit(account, null);

        // TODO[infra-auth satoken]: StpUtil.logout();
        log.info("注销c端用户完成，accountId: {}", accountId);
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public int recycleCanceledMember() {
        AccountQuery query = new AccountQuery();
        LocalDateTime expireBefore = LocalDateTime.now().minusDays(1);
        query.setState(AccountEnum.State.DESTROY);
        query.setCancelTimeBefore(expireBefore);
        List<AccountVO> accountList = accountRepository.accountList(query);
        int size = accountList.size();
        if (size == 0) {
            return 0;
        }
        // 物理删前按注销时保留的 identityList 逐身份清理: 删身份实体 + 解绑角色
        for (AccountVO account : accountList) {
            for (String code : StrUtil.split(account.getIdentityList(), ',', true, true)) {
                AbsIdentityPolicySupport.getPolicy(Long.valueOf(code)).delete(account.getId());
            }
        }
        List<Long> idList = accountList.stream().map(AccountVO::getId).toList();
        log.info("回收已注销用户账号{}", idList);
        accountRepository.accountDelete(idList);
        log.info("回收已注销用户账号完成，过期界限: {}, 删除行数: {}", expireBefore, size);
        return size;
    }

    /**
     * 按ID取会员主数据, 不存在直接抛
     *
     * @param memberId 会员账号ID
     * @return 会员视图
     */
    private MemberVO loadMember(Long memberId) {
        MemberVO member = memberRepository.member(memberId);
        ThrowsException.isNull(member, BaseErrorCode.NODATA, "会员记录不存在");
        return member;
    }

    /**
     * 三拆分常住地拼成单列
     *
     * @param req 会员入参
     * @return 逗号分隔的常住地, 三者全空则 null
     */
    private String joinResidence(MemberReq req) {
        if (StrUtil.isAllBlank(req.getResidenceProvince(), req.getResidenceCity(), req.getResidenceDistrict())) {
            return null;
        }
        return StrUtil.join(",", StrUtil.nullToEmpty(req.getResidenceProvince()),
                StrUtil.nullToEmpty(req.getResidenceCity()),
                StrUtil.nullToEmpty(req.getResidenceDistrict()));
    }
}
