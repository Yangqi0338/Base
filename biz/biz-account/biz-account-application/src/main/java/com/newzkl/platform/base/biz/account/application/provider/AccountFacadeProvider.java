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
import com.newzkl.platform.base.biz.account.domain.service.InviteTreeDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.model.invitetree.dto.InviteTreeDTO;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountPhoneRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteChainRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcItem;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.InviteTeamCountRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteTreeBindRpcReq;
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
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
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
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountFacadeProvider implements AccountFacade {

    /**
     * 邀请链默认追溯深度, 对齐分佣首版 1~4 代口径
     */
    private static final int DEFAULT_CHAIN_DEPTH = 4;

    private final AccountRepository accountRepository;
    private final MemberRepository memberRepository;
    private final AccountDomain accountDomain;
    private final ChannelClientDomain channelDomain;
    private final UserClientDomain userDomain;
    private final InviteTreeDomain inviteTreeDomain;

    @Override
    public List<AccountGroupVO> listAccountByIds(AccountIdListRpcQuery rpcQuery) {
        AccountEnum.Client client = rpcQuery.getClient();
        List<Long> accountIdList = rpcQuery.getAccountIdList();
        if (CollUtil.isEmpty(accountIdList)) {
            return List.of();
        }
        AccountQuery query = new AccountQuery();
        query.setIdList(accountIdList);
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
    public List<Long> queryAccountIdsByPhone(AccountPhoneRpcQuery query) {
        if (query == null || StrUtil.isBlank(query.getPhone())) {
            return List.of();
        }
        AccountQuery accountQuery = new AccountQuery();
        accountQuery.setPhone(query.getPhone());
        accountQuery.setClient(query.getClient());
        List<Long> idList = accountRepository.findIdList(accountQuery);
        if (CollUtil.isEmpty(idList)) {
            return List.of();
        }
        return idList.stream().filter(java.util.Objects::nonNull).distinct().toList();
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
        accountGroupVO.setLastLoginTime(account.getLastLoginTime());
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
            channelReq.setState(ChannelEnum.State.OPEN);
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
    @Transactional(rollbackFor = Exception.class)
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
            saveReq.setChannelSource(req.getChannelSource());
            saveReq.setChannelSourceId(req.getChannelSourceId());
            AbsIdentityPolicy policy = AbsIdentityPolicySupport.getPolicy(req.getIdentity());
            policy.register(saveReq);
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
     * <p>数据来源 = invite_tree 实时树: secondLevel 为 true 间推口径 (depth=2), 否则直推口径 (depth=1),
     * 分页与 total 同树查询口径, 按绑定时间倒序; 每行回填 inviteeCount (该账号的直推人数, depth=1 批量分组统计);
     * 账号展示信息 USER 端行优先 (树节点端无关), 已注销账号不剔除, 邀请为既成事实;
     * 无树账号 (存量) total 为 0 列表为空</p>
     */
    @Override
    public InviteePageRpcVO inviteePage(InviteePageRpcQuery query) {
        int depth = Boolean.TRUE.equals(query.getSecondLevel()) ? 2 : 1;
        Long inviterAccountId = query.getInviterAccountId();
        long total = inviteTreeDomain.countDescendants(inviterAccountId, depth, depth);
        List<InviteTreeDTO> edges = inviteTreeDomain.pageDescendants(inviterAccountId, depth, depth,
                query.getPageNo(), query.getPageSize());
        if (edges.isEmpty()) {
            InviteePageRpcVO vo = new InviteePageRpcVO();
            vo.setTotal(total);
            vo.setList(List.of());
            return vo;
        }
        List<Long> inviteeIds = edges.stream().map(InviteTreeDTO::getDescendantId).toList();
        Map<Long, AccountVO> accountMap = new HashMap<>();
        for (AccountVO account : accountRepository.accountList(accountQueryByIdList(inviteeIds))) {
            // 同一账号全端共享树节点, 展示信息取 USER 端行, 无 USER 行取任一端
            accountMap.merge(account.getId(), account, (existing, candidate) ->
                    AccountEnum.Client.USER == candidate.getClient() ? candidate : existing);
        }
        Map<Long, Long> inviteeCountMap = inviteTreeDomain.directInviteeCounts(inviteeIds, 1);
        List<InviteePageRpcItem> items = edges.stream().map(edge -> {
            InviteePageRpcItem item = new InviteePageRpcItem();
            item.setAccountId(edge.getDescendantId());
            AccountVO account = accountMap.get(edge.getDescendantId());
            item.setNickname(Objects.isNull(account) ? null : account.getNickname());
            item.setHead(Objects.isNull(account) ? null : account.getHead());
            item.setMaskedPhone(Objects.isNull(account) || StrUtil.isBlank(account.getPhone())
                    ? "" : DesensitizedUtil.mobilePhone(account.getPhone()));
            item.setInviteTime(edge.getCreateTime());
            item.setInviteeCount(inviteeCountMap.getOrDefault(edge.getDescendantId(), 0L));
            return item;
        }).toList();
        InviteePageRpcVO vo = new InviteePageRpcVO();
        vo.setTotal(total);
        vo.setList(items);
        return vo;
    }

    /**
     * 按账号id集合构造账号查询条件 (不限端)
     *
     * @param accountIdList 账号id集合
     * @return 查询条件
     */
    private AccountQuery accountQueryByIdList(List<Long> accountIdList) {
        AccountQuery accountQuery = new AccountQuery();
        accountQuery.setAccountIdList(accountIdList);
        return accountQuery;
    }

    /**
     * 绑定邀请关系: 被邀请账号挂到邀请账号下
     *
     * <p>透传 {@link InviteTreeDomain#bind}, 防环校验与锁在 domain; 校验不通过直接抛业务异常</p>
     */
    @Override
    @DistributedLock(key = "'invite-tree:bind:' + #req.descendantAccountId", waitTime = 10, leaseTime = 30)
    public boolean bindInvite(InviteTreeBindRpcReq req) {
        inviteTreeDomain.bind(req.getDescendantAccountId(), req.getAncestorAccountId());
        return true;
    }

    /**
     * 查邀请祖先链
     *
     * <p>透传 {@link InviteTreeDomain#ancestors}, 最大追溯深度空/小于 1 取 {@link #DEFAULT_CHAIN_DEPTH}</p>
     */
    @Override
    public List<Long> inviteChain(InviteChainRpcQuery query) {
        int maxDepth = Objects.isNull(query.getMaxDepth()) || query.getMaxDepth() < 1
                ? DEFAULT_CHAIN_DEPTH : query.getMaxDepth();
        return inviteTreeDomain.ancestors(query.getDescendantAccountId(), maxDepth);
    }

    /**
     * 查团队人数
     *
     * <p>透传 {@link InviteTreeDomain#countDescendants}, 深度下限空/小于 1 取 1, 上限空/小于 1 取不限</p>
     */
    @Override
    public Long inviteTeamCount(InviteTeamCountRpcQuery query) {
        int minDepth = Objects.isNull(query.getMinDepth()) || query.getMinDepth() < 1 ? 1 : query.getMinDepth();
        int maxDepth = Objects.isNull(query.getMaxDepth()) || query.getMaxDepth() < 1
                ? Integer.MAX_VALUE : query.getMaxDepth();
        return inviteTreeDomain.countDescendants(query.getAncestorAccountId(), minDepth, maxDepth);
    }

    @Override
    public String ensureMemberNo(AccountIdRpcQuery query) {
        return memberRepository.ensureMemberNo(query.getAccountId());
    }
}
