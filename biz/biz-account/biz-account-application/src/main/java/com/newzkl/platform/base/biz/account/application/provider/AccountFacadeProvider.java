package com.newzkl.platform.base.biz.account.application.provider;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.DesensitizedUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicy;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicySupport;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcItem;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.MemberBriefRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.MemberBriefRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.MemberNicknameRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.WxBindRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.WxOpenIdRpcQuery;
import com.newzkl.platform.base.biz.account.model.auth.req.IdentityCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.dto.ChannelDTO;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.req.AccountReq;
import com.newzkl.platform.base.biz.account.model.req.ChannelReq;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelRegisterReq;
import com.newzkl.platform.base.common.ddd.facade.IdentityRegisterRpcReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountFacadeProvider implements AccountFacade {

    private final AccountRepository accountRepository;
    private final MemberRepository memberRepository;
    private final AccountDomain accountDomain;
    private final ChannelClientDomain channelDomain;
    private final UserClientDomain userDomain;

    @Override
    public List<AccountGroupVO> listAccountByIds(AccountIdListRpcQuery rpcQuery) {
        AccountEnum.Client client = rpcQuery.getClient();
        List<Long> accountIdList = rpcQuery.getAccountIdList();
        AccountQuery query = new AccountQuery();
        query.setAccountIdList(accountIdList);
        query.setClient(client);
        List<AccountVO> accountVOList = accountRepository.accountList(query);
        return TransferUtils.transfers(accountVOList, AccountGroupVO::new);
    }

    @Override
    public List<Long> listStaffAccountIds(AccountIdRpcQuery rpcQuery) {
        Long accountId = rpcQuery.getAccountId();
        if (accountId == null) {
            return List.of();
        }
        AccountVO self = accountRepository.account(rpcQuery.getClient(), accountId);
        if (self == null) {
            return List.of();
        }
        // pid 兼作邀请关系, 不能定位租户; mainAccountId 主账号为 0, 员工为主账号ID
        Long mainAccountId = self.getMainAccountId();
        Long tenantId = mainAccountId == null || mainAccountId == 0 ? self.getId() : mainAccountId;
        AccountQuery query = new AccountQuery();
        query.setClient(rpcQuery.getClient());
        query.setMainAccountId(tenantId);
        return accountRepository.findIdList(query);
    }

    @Override
    public List<Long> queryMember(MemberNicknameRpcQuery rpcQuery) {
        String nickname = rpcQuery.getNickname();
        AccountQuery query = new AccountQuery();
        query.setNickname(nickname);
        query.setClient(AccountEnum.Client.USER);
        return accountRepository.findIdList(query);
    }

    @Override
    public AccountGroupVO accountInfo(AccountIdRpcQuery rpcQuery) {
        AccountEnum.Client client = rpcQuery.getClient();
        Long id = rpcQuery.getAccountId();
        AccountVO account = accountRepository.account(client,id);
        if (account == null) {
            return null;
        }
        AccountGroupVO accountGroupVO = new AccountGroupVO();
        accountGroupVO.setId(account.getId());
        accountGroupVO.setNickname(account.getNickname());
        accountGroupVO.setPhone(account.getPhone());
        accountGroupVO.setHead(account.getHead());
        accountGroupVO.setPidList(account.getPidList());
        return accountGroupVO;

    }

    @Override
    public boolean registerChannel(ChannelRegisterReq req) {
        Long accountId = req.getAccountId();
        AccountEnum.Identity identity = req.getIdentity();
        CommonEnum.YesOrNo storePermission = req.getStorePermission();
        String phone = req.getContactPhone();
        String contactName = req.getContactName();
        String storeName = req.getStoreName();

        if (AccountEnum.Identity.CHANNEL == identity) {
            ChannelReq channelReq = new ChannelReq();
            // 渠道商购买门店回填: channelEdit 以 id 定位, 缺 id 会更新 0 行且静默返回 false
            channelReq.setId(accountId);
            // TODO(temp-compile): ChannelReq#state 已是 AccountEnum.State，OPEN 赋值类型不匹配，暂不写渠道状态，待定方案 B1/B2 后修复
            // channelReq.setState(ChannelEnum.State.OPEN);
            channelReq.setStorePermission(storePermission);
            channelReq.setContactsName(contactName);
            channelReq.setStoreName(storeName);
            channelReq.setContactsWay(phone);

            return channelDomain.channelEdit(channelReq);
        } else {
            AccountVO accountVO = accountRepository.account(identity.getClient(), accountId);
            List<MemberVO> memberVOS = memberRepository.selectMemberByAccountIdList(List.of(accountId));
            MemberVO memberVO = CollUtil.getFirst(memberVOS);
            if (memberVO == null) {
                return false;
            }

            IdentityRegisterRpcReq rpcReq = new IdentityRegisterRpcReq();
            rpcReq.setClient(AccountEnum.Client.CHANNEL);
            rpcReq.setUsername(accountVO.getUsername());
            rpcReq.setPassword(accountVO.getPassword());
            rpcReq.setIdentity(AccountEnum.Identity.CHANNEL);
            rpcReq.setPhone(accountVO.getPhone());
            rpcReq.setOrigin(AccountEnum.Origin.SELF_REGISTER);
            rpcReq.setNickname(req.getStoreName());
            rpcReq.setHead(accountVO.getHead());
            rpcReq.setOpenId(memberVO.getOpenId());
            rpcReq.setUnionId(memberVO.getUnionId());
            rpcReq.setStorePermission(CommonEnum.YesOrNo.YES);
            rpcReq.setId(accountVO.getId());
            AccountRpcVO register = register(List.of(rpcReq));


            return register != null;
        }
    }

    @Override
    public AccountRpcVO accountInfo(AccountRpcQuery query) {
        AccountVO account = accountRepository.account(TransferUtils.transfer(query, AccountQuery.class));
        return TransferUtils.transfer(account, AccountRpcVO.class);
    }

    @Override
    public List<AccountRpcVO> accountInfoList(AccountRpcQuery query) {
        List<AccountVO> accountList = accountRepository.accountList(TransferUtils.transfer(query, AccountQuery.class));
        return TransferUtils.transfers(accountList, AccountRpcVO.class);
    }

    @Override
    public AccountRpcVO register(List<IdentityRegisterRpcReq> registerRpcReq) {
        AccountRpcVO mainAccount = null;
        for (int i = 0; i < registerRpcReq.size(); i++) {
            IdentityRegisterRpcReq req = registerRpcReq.get(i);
            // 保存 account
            AccountVO account = accountDomain.register(req);

            // 角色初始化: 组装身份初始化参数并分发到对应角色策略
            IdentityCustomSaveReq saveReq = new IdentityCustomSaveReq();
            saveReq.setId(account.getId());
            saveReq.setNickname(req.getNickname());
            saveReq.setHead(req.getHead());
            saveReq.setRegisterOnce(req.isRegisterOnce());
            saveReq.setOpenId(req.getOpenId());
            saveReq.setUnionId(req.getUnionId());
            saveReq.setStorePermission(req.getStorePermission());
            saveReq.setInviteIdentityList(req.getInviteIdentityList());
            saveReq.setInviteAccountId(req.getInviteAccountId());
            saveReq.setMarketSupplierId(req.getMarketSupplierId());
            AbsIdentityPolicy policy = AbsIdentityPolicySupport.getPolicy(req.getIdentity());
            policy.customRegister(saveReq);
            // 端默认身份(自助注册主账号)自动授本端超管; 非默认身份(如员工)由管理员分配, 不触发
            policy.autoBindDefaultSuperAdmin(account.getId());

            // 首个为主角色账号, 回传供上游注册后登录
            if (i == 0) {
                mainAccount = TransferUtils.transfer(account, AccountRpcVO::new);
            }
        }
        return mainAccount;
    }

    @Override
    public boolean accountEdit(AccountRpcVO rpcVO) {
        AccountReq req = TransferUtils.transfer(rpcVO, AccountReq.class);
        return accountDomain.accountEdit(req);
    }

    @Override
    public boolean bindWx(WxBindRpcReq bindReq) {
        AccountEnum.Identity identity = bindReq.getIdentity();
        Long accountId = bindReq.getAccountId();
        String openId = bindReq.getOpenId();
        String unionId = bindReq.getUnionId();
        if (identity == null || accountId == null) {
            return false;
        }
        boolean bound;
        switch (identity) {
            case MEMBER -> bound = userDomain.bindMemberWx(accountId, openId, unionId);
            case CHANNEL -> bound = channelDomain.bindChannelWx(accountId, openId, unionId);
            default -> {
                return false;
            }
        }
        // 绑定成功后置 account.wxPermission = YES, 供后续快速判断
        if (bound && StrUtil.isNotBlank(openId)) {
            AccountReq req = new AccountReq();
            req.setId(accountId);
            req.setIdentity(identity);
            req.setWxPermission(CommonEnum.YesOrNo.YES);
            accountDomain.accountEdit(req);
        }
        return bound;
    }

    @Override
    public String queryWxOpenId(WxOpenIdRpcQuery query) {
        Long accountId = query.getAccountId();
        AccountEnum.Identity identity = query.getIdentity();
        if (accountId == null) {
            return null;
        }
        if (identity == AccountEnum.Identity.MEMBER || identity == null) {
            MemberVO member = userDomain.member(accountId);
            if (member != null && StrUtil.isNotBlank(member.getOpenId())) {
                return member.getOpenId();
            }
        }
        if (identity == AccountEnum.Identity.CHANNEL  || identity == null) {
            ChannelDTO channel = channelDomain.channelBase(accountId);
            return channel == null ? null : channel.getOpenId();
        }
        return null;
    }

    @Override
    public MemberBriefRpcVO memberBrief(MemberBriefRpcQuery query) {
        Long accountId = query.getAccountId();
        if (accountId == null) {
            return null;
        }
        MemberVO member = userDomain.member(accountId);
        if (member == null) {
            return null;
        }
        MemberBriefRpcVO rpcVO = new MemberBriefRpcVO();
        rpcVO.setAccountId(accountId);
        // 昵称/头像已是 account 侧列, member 表无此列
        AccountVO account = accountRepository.account(AccountEnum.Client.USER, accountId);
        if (account != null) {
            rpcVO.setNickname(account.getNickname());
            rpcVO.setHead(account.getHead());
        }
        rpcVO.setBackgroundImg(member.getBackgroundImg());
        return rpcVO;
    }

    /**
     * 分页查被邀账号
     *
     * <p>secondLevel 为 true 时间推口径 (inviterAccountId 的直邀下级所邀账号, 只算第 2 层), 否则直邀口径;
     * 每行回填 inviteeCount (该账号的直邀人数, 按当页账号批量分组统计); total 与列表同查询口径,
     * 已注销账号不剔除, 邀请为既成事实</p>
     */
    @Override
    public InviteePageRpcVO inviteePage(InviteePageRpcQuery query) {
        AccountQuery accountQuery = new AccountQuery();
        if (Boolean.TRUE.equals(query.getSecondLevel())) {
            accountQuery.setSecondLevelInviterAccountId(query.getInviterAccountId());
        } else {
            accountQuery.setInviteAccountId(query.getInviterAccountId());
        }
        accountQuery.setPageNo(Objects.isNull(query.getPageNo()) || query.getPageNo() < 1 ? 1 : query.getPageNo());
        accountQuery.setPageSize(Objects.isNull(query.getPageSize()) || query.getPageSize() < 1 ? 10 : query.getPageSize());
        accountQuery.addDescSortField("create_time");
        Page<AccountVO> page = accountRepository.accountPage(accountQuery);
        Map<Long, Long> inviteeCountMap = accountRepository.inviteeCountMap(
                page.getRecords().stream().map(AccountVO::getId).toList());
        List<InviteePageRpcItem> items = page.getRecords().stream().map(account -> {
            InviteePageRpcItem item = new InviteePageRpcItem();
            item.setAccountId(account.getId());
            item.setNickname(account.getNickname());
            item.setHead(account.getHead());
            item.setMaskedPhone(StrUtil.isBlank(account.getPhone()) ? "" : DesensitizedUtil.mobilePhone(account.getPhone()));
            item.setInviteTime(account.getCreateTime());
            item.setInviteeCount(inviteeCountMap.getOrDefault(account.getId(), 0L));
            return item;
        }).toList();
        InviteePageRpcVO vo = new InviteePageRpcVO();
        vo.setTotal(page.getTotal());
        vo.setList(items);
        return vo;
    }
}
