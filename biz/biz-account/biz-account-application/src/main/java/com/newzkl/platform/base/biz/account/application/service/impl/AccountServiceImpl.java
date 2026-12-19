package com.newzkl.platform.base.biz.account.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.application.service.AccountService;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatVO;
import com.newzkl.platform.base.biz.account.domain.adapt.api.PermissionApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreBriefVO;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicySupport;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.ChannelRepository;
import com.newzkl.platform.base.biz.account.domain.repository.EmpRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.model.assembler.AccountAssembler;
import com.newzkl.platform.base.biz.account.model.auth.req.IdentityCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.req.*;
import com.newzkl.platform.base.biz.account.model.res.AccountAggRes;
import com.newzkl.platform.base.biz.account.model.res.SubAccountDetailRes;
import com.newzkl.platform.base.biz.account.model.vo.AppAccountRes;
import com.newzkl.platform.base.common.ddd.facade.IdentityRegisterRpcReq;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.biz.account.model.vo.ChannelVO;
import com.newzkl.platform.base.biz.account.model.vo.EmpVO;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import org.springframework.transaction.annotation.Transactional;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * @author muc_fang
 * @Description:

 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountDomain accountDomain;
    private final AccountRepository accountRepository;
    private final AccountAssembler accountAssembler;
    private final PermissionApi permissionApi;
    private final MemberRepository memberRepository;
    private final EmpRepository empRepository;
    private final ChannelRepository channelRepository;
    private final StoreApi storeApi;
    private final MemberDealStatApi memberDealStatApi;

    @Override
    public Page<AccountAggRes> aggPage(AccountQuery query) {
        List<Identity> identityList = query.getIdentityList();
        ThrowsException.isTrue(CollUtil.isEmpty(identityList), AccountErrorCode.PARAM_ERROR, "身份不能为空");
        // 跨端聚合: 不按 client 过滤 account, 只按 identityList 过滤
        query.setClient(null);

        Page<AccountVO> accountPage = accountRepository.accountPage(query);
        if (accountPage == null || CollUtil.isEmpty(accountPage.getRecords())) {
            return new Page<>();
        }
        List<Long> idList = CollUtil.map(accountPage.getRecords(), AccountVO::getId, true);

        Map<Identity, Map<Long, Object>> identityMaps = loadIdentityMaps(identityList, idList);
        Map<Long, List<String>> roleMap = loadRoleCodes(accountPage.getRecords());

        Page<AccountAggRes> aggPage = TransferUtils.transferPage(accountPage,
                accountVO -> assembleAgg(identityList, accountVO, identityMaps,
                        roleMap.getOrDefault(accountVO.getId(), new ArrayList<>())));
        fillMemberStore(aggPage.getRecords());
        return aggPage;
    }

    @Override
    public AccountAggRes aggDetail(List<Identity> identityList, Long accountId) {
        ThrowsException.isTrue(CollUtil.isEmpty(identityList) || accountId == null, AccountErrorCode.PARAM_ERROR, "身份与账号 ID 不能为空");
        AccountQuery accountQuery = new AccountQuery();
        accountQuery.setId(accountId);
        List<AccountVO> accountVOList = accountRepository.accountList(accountQuery);
        ThrowsException.isTrue(CollUtil.isEmpty(accountVOList), AccountErrorCode.PARAM_ERROR, "账号不存在");
        List<Long> idList = List.of(accountId);
        Map<Identity, Map<Long, Object>> identityMaps = loadIdentityMaps(identityList, idList);
        Map<Long, List<String>> roleMap = loadRoleCodes(accountVOList);
        AccountAggRes agg = assembleAgg(identityList, accountVOList.getFirst(), identityMaps,
                roleMap.getOrDefault(accountId, new ArrayList<>()));
        fillMemberStore(List.of(agg));
        fillMemberDealStats(List.of(agg));
        return agg;
    }

    /**
     * 按传入身份批量加载各身份表
     *
     * @param identityList 身份列表, 决定查哪几张身份表
     * @param idList       账号 ID 列表, 调用方保证非空
     * @return identity 到 (account id → 身份视图) 的映射
     */
    private Map<Identity, Map<Long, Object>> loadIdentityMaps(
            List<Identity> identityList, List<Long> idList) {
        Map<Identity, Map<Long, Object>> maps = new HashMap<>();
        for (Identity identity : identityList) {
            Map<Long, Object> m = new HashMap<>();
            switch (identity) {
                case MEMBER -> memberRepository.selectMemberByAccountIdList(idList)
                        .forEach(vo -> m.put(vo.getId(), vo));
                case EMP -> empRepository.listByIdList(idList)
                        .forEach(vo -> m.put(vo.getId(), vo));
                case SUPPLIER -> {
                    if (CollUtil.isNotEmpty(idList)) {
                        AbsIdentityPolicySupport.getPolicy(identity).listByIds(idList)
                                .forEach(vo -> m.put(vo.getId(), vo));
                    }
                }
                case CHANNEL -> channelRepository.listByIdList(idList)
                        .forEach(vo -> m.put(vo.getId(), vo));
                default -> {
                    // PLATFORM / PARTNER / MMT_CHANNEL 无身份表, 内层 map 保持空
                }
            }
            maps.put(identity, m);
        }
        return maps;
    }

    /**
     * 按账号各自 client 分组查角色编码列表
     *
     * @param accountList 本页账号视图列表
     * @return account id 到角色编码列表的映射
     */
    private Map<Long, List<String>> loadRoleCodes(List<AccountVO> accountList) {
        Map<AccountEnum.Client, List<Long>> clientGroups = new HashMap<>();
        for (AccountVO vo : accountList) {
            if (vo.getClient() == null) {
                continue;
            }
            clientGroups.computeIfAbsent(vo.getClient(), k -> new ArrayList<>()).add(vo.getId());
        }
        Map<Long, List<String>> roleMap = new HashMap<>();
        clientGroups.forEach((client, ids) ->
                roleMap.putAll(permissionApi.findRoleCodeByAccountIdList(client, ids)));
        return roleMap;
    }

    /**
     * 解析账号身份 csv 为身份枚举列表
     *
     * @param csv 账号身份 csv (如 "1000,1001")
     * @return 身份枚举列表, 空串或无法识别时返回空列表
     */
    private List<Identity> parseIdentityList(String csv) {
        if (StrUtil.isBlank(csv)) {
            return new ArrayList<>();
        }
        return StrUtil.split(csv, ",").stream()
                .map(code -> Identity.getByCode(Long.valueOf(code)))
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * 装配单行账号聚合根
     *
     * @param identityList 本次查询传入的身份列表, 决定回填哪些槽
     * @param accountVO    账号视图, 非 null
     * @param identityMaps identity 到 (account id → 身份视图) 的映射
     * @param roleCodes    角色编码列表, 无角色传空列表
     * @return 聚合根, 永不为 null
     */
    private AccountAggRes assembleAgg(List<Identity> identityList, AccountVO accountVO,
                                      Map<Identity, Map<Long, Object>> identityMaps,
                                      List<String> roleCodes) {
        AccountAggRes agg = TransferUtils.transfer(accountVO, AccountAggRes.class, null,
                CopyOptions.create().setIgnoreProperties("identityList"));
        agg.setIdentityList(parseIdentityList(accountVO.getIdentityList()));
        agg.setRoleList(roleCodes);

        for (Identity identity : identityList) {
            Object vo = identityMaps.getOrDefault(identity, Collections.emptyMap()).get(accountVO.getId());
            switch (identity) {
                case MEMBER -> agg.setMember((MemberVO) vo);
                case EMP -> agg.setEmp((EmpVO) vo);
                case SUPPLIER -> agg.setSupplier(TransferUtils.transfer(vo, SupplierOutVO.class));
                case CHANNEL -> agg.setChannel((ChannelVO) vo);
                default -> {
                    // PLATFORM / PARTNER / MMT_CHANNEL 无身份表, 无槽可填
                }
            }
        }
        return agg;
    }

    /**
     * 按页批量回填会员身份槽关联门店
     *
     * @param records 账号聚合分页记录
     */
    private void fillMemberStore(List<AccountAggRes> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> memberIdList = records.stream()
                .filter(record -> record.getMember() != null)
                .map(AccountAggRes::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(memberIdList)) {
            return;
        }
        Map<Long, StoreBriefVO> storeMap = storeApi.storeBriefByAccountIds(memberIdList);
        if (CollUtil.isEmpty(storeMap)) {
            return;
        }
        for (AccountAggRes record : records) {
            StoreBriefVO store = storeMap.get(record.getId());
            if (record.getMember() == null || store == null) {
                continue;
            }
            record.getMember().setStoreId(store.getId());
            record.getMember().setStoreName(store.getName());
        }
    }

    /**
     * 回填会员身份槽累计成交统计
     *
     * @param records 账号聚合详情记录
     */
    private void fillMemberDealStats(List<AccountAggRes> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> memberIdList = records.stream()
                .filter(record -> record.getMember() != null)
                .map(AccountAggRes::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(memberIdList)) {
            return;
        }
        Map<Long, MemberDealStatVO> statMap = memberDealStatApi.memberDealStats(memberIdList);
        for (AccountAggRes record : records) {
            if (record.getMember() == null) {
                continue;
            }
            MemberDealStatVO stat = statMap == null ? null : statMap.get(record.getId());
            record.getMember().setCountDealNumber(stat == null || stat.getCountDealNumber() == null
                    ? 0 : stat.getCountDealNumber());
            record.getMember().setCountDealAmount(stat == null || stat.getCountDealAmount() == null
                    ? Money.ZERO : stat.getCountDealAmount());
        }
    }

    @Override
    public void disableAccount(AdminDisableAccountReq req) {
        AccountVO account = accountDomain.account(req.getClient(), req.getId());

        ThrowsException.isTrue(account.getState() == AccountEnum.State.DESTROY, AccountErrorCode.PARAM_ERROR, "用户已注销，不可操作");
        ThrowsException.isTrue(req.getState() != AccountEnum.State.DISABLE && req.getState() != AccountEnum.State.ENABLE, AccountErrorCode.PARAM_ERROR, "只能进行启用或者禁用");

        // 仅改 account 状态: 只带 id/client/state 三列落库, 关联身份实体状态不变
        AccountVO update = new AccountVO();
        update.setId(account.getId());
        update.setClient(account.getClient());
        update.setState(req.getState());
        accountRepository.accountEdit(update, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DistributedLock(key = "'account:phone:' + #req.phone", waitTime = 10, leaseTime = 30)
    public Long identityCreate(AdminRegisterIdentityReq req) {
        Identity identity = req.getIdentity();

        // 账号占用校验: 按手机号+端查在库账号
        // 注销只改状态并回收 username(改写为 id), phone 仍在, 物理删除由定时任务回收
        // 故此处按 phone 命中即视为占用, 待注销行被清理后方可复用
        AccountQuery existQuery = new AccountQuery();
        existQuery.setPhone(req.getPhone());
        existQuery.setClient(identity.getClient());
        ThrowsException.isTrue(accountRepository.selectCount(existQuery) > 0, AccountErrorCode.EXIST_USERNAME);

        // 员工建号: 同手机号已有非 ADMIN 端账号且无 ADMIN 端账号时, 复用其 id
        // account 主键为 (id, client), 同一自然人跨端共享唯一 id, 不另生成第二 id
        Long reuseAccountId = null;
        if (AccountEnum.Identity.EMP == identity) {
            AccountQuery phoneQuery = new AccountQuery();
            phoneQuery.setPhone(req.getPhone());
            List<AccountVO> samePhoneAccountList = accountRepository.accountList(phoneQuery);
            reuseAccountId = samePhoneAccountList.stream()
                    .filter(it -> AccountEnum.Client.ADMIN != it.getClient())
                    .map(AccountVO::getId)
                    .findFirst()
                    .orElse(null);
        }

        // 落 account: 登录账号缺省用手机号, 拿回自增 id
        IdentityRegisterRpcReq rpcReq = accountAssembler.register2RpcReq(req);
        rpcReq.setIdentity(identity);
        rpcReq.setClient(identity.getClient());
        rpcReq.setUsername(StrUtil.blankToDefault(req.getUsername(), req.getPhone()));
        rpcReq.setId(reuseAccountId);
        AccountVO account = accountDomain.register(rpcReq);

        // 角色初始化: 组装身份初始化参数并分发到对应角色策略(含账号-角色绑定)
        // req 无 id, 需回填注册拿到的 account id 供策略消费
        IdentityCustomSaveReq saveReq = accountAssembler.register2CustomSaveReq(req);
        saveReq.setId(account.getId());
        IdentityRegisterRes registerRes = AbsIdentityPolicySupport.getPolicy(identity)
                .register(saveReq);

        // 注册失败则抛出异常
        ThrowsException.isTrue(registerRes.getErrorCode() != null, registerRes.getErrorCode());

        return account.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DistributedLock(key = "'account:phone:' + #req.phone + ':' + #req.id", waitTime = 10, leaseTime = 30)
    public Long subSave(SubAccountSaveReq req) {
        AccountEnum.Client client = SecurityUtils.getClient();
        Long mainId = SecurityUtils.getAccountId();
        // id 非空走编辑, 否则新增
        if (req.getId() != null) {
            return subEdit(client, req);
        }
        return subCreate(client, mainId, req);
    }

    /**
     * 新增子账号: 继承主账号身份建号并绑角色
     *
     * @param client 当前登录端
     * @param mainId 当前登录主账号id
     * @param req    子账号请求(id 空)
     * @return 子账号id
     */
    private Long subCreate(AccountEnum.Client client, Long mainId, SubAccountSaveReq req) {
        // 新增 password 必填(编辑非必填, 故未走 @NotBlank, 此处手动校验)
        ThrowsException.isTrue(StrUtil.isBlank(req.getPassword()), AccountErrorCode.PARAM_ERROR, "密码不能为空");
        // 主账号存在校验(不存在抛)
        AccountVO main = accountDomain.account(client, mainId);

        // username 空则用手机号(同 emp)
        String username = StrUtil.blankToDefault(req.getUsername(), req.getPhone());
        // username 主账号内唯一: pid=mainId + username 命中即占用
        AccountQuery uq = new AccountQuery();
        uq.setClient(client);
        uq.setPid(mainId);
        uq.setUsername(username);
        ThrowsException.isTrue(accountRepository.selectCount(uq) > 0, AccountErrorCode.EXIST_USERNAME);
        // phone 必填, 校验端内占用
        AccountQuery pq = new AccountQuery();
        pq.setClient(client);
        pq.setPhone(req.getPhone());
        ThrowsException.isTrue(accountRepository.selectCount(pq) > 0, AccountErrorCode.EXIST_USERNAME);

        // 组 RPC: identity 继承主账号(主账号 identityList 首个身份)
        Identity identity = resolveMainIdentity(main);
        IdentityRegisterRpcReq rpc = accountAssembler.subSave2RpcReq(req);
        rpc.setClient(client);
        rpc.setIdentity(identity);
        rpc.setUsername(username);
        rpc.setPid(mainId);
        // 祖先链: 主账号 pidList + 主账号id + ','
        rpc.setPidList(BizUtil.getPidList(main.getPidList(), mainId));
        rpc.setMainAccountId(mainId);
        rpc.setOrigin(AccountEnum.Origin.MAIN_CREATE);
        AccountVO sub = accountDomain.register(rpc);

        // 绑角色 + recalc 派生
        if (CollUtil.isNotEmpty(req.getRoleIds())) {
            permissionApi.bindRoles(client, sub.getId(), new ArrayList<>(req.getRoleIds()));
        }
        return sub.getId();
    }

    /**
     * 编辑子账号: 归属校验后改昵称/手机号, password 非空则重置。角色不动(绑角色走独立 /bindRoles)
     *
     * @param client 当前登录端
     * @param req    子账号请求(id 非空)
     * @return 子账号id
     */
    private Long subEdit(AccountEnum.Client client, SubAccountSaveReq req) {
        AccountVO sub = assertSubOwnership(req.getId());
        // 改绑手机号: 端内唯一(排除自身), 配合 @DistributedLock 防并发双写
        assertPhoneNotOccupied(sub, req.getPhone());
        AccountVO update = new AccountVO();
        update.setId(sub.getId());
        update.setClient(sub.getClient());
        update.setNickname(req.getNickname());
        update.setPhone(req.getPhone());
        if (StrUtil.isNotBlank(req.getPassword())) {
            update.setPassword(sub.getNewPassword(req.getPassword()));
        }
        accountRepository.accountEdit(update, null);
        return sub.getId();
    }

    @Override
    public Page<SubAccountDetailRes> subPage(SubAccountQuery query) {
        AccountEnum.Client client = SecurityUtils.getClient();
        Long mainId = SecurityUtils.getAccountId();

        AccountQuery q = accountAssembler.subQuery2Query(query);
        q.setClient(client);
        q.setPid(mainId);

        Page<AccountVO> page = accountRepository.accountPage(q);
        Map<Long, List<Long>> roleMap = permissionApi.findRoleByAccountIdList(
                client, CollUtil.map(page.getRecords(), AccountVO::getId, true));
        return TransferUtils.transferPage(page, vo -> {
            SubAccountDetailRes r = accountAssembler.vo2SubDetailRes(vo);
            r.setRoleIds(roleMap.getOrDefault(vo.getId(), new ArrayList<>()));
            return r;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void subDelete(Long id) {
        AccountVO sub = assertSubOwnership(id);
        // 清空该账号 ACCOUNT_ROLE 绑定(空集=清空)并 recalc 派生
        permissionApi.bindRoles(SecurityUtils.getClient(), sub.getId(), new ArrayList<>());
        // 逻辑删账号(del_flag=1, @TableLogic)
        accountRepository.accountDelete(List.of(sub.getId()));
    }

    @Override
    public AppAccountRes appDetail(Long accountId, AccountEnum.Client client) {
        AccountVO account = accountDomain.account(client, accountId);
        List<Long> idList = List.of(accountId);
        List<Identity> identityList = List.of(Identity.CHANNEL, Identity.MEMBER);
        Map<Identity, Map<Long, Object>> identityMaps = loadIdentityMaps(identityList, idList);
        AccountAggRes accountAggRes = assembleAgg(identityList, account, identityMaps,
                new ArrayList<>());
        // 渠道商店铺名/门店地址以 store 表为准(store.id 与渠道商账号 id 同值),
        // 覆写 channel 表冗余的 store_name, LOGO 作为数字门店地址 storeUrl 透传
        ChannelVO channel = accountAggRes.getChannel();
        if (channel != null) {
            StoreBriefVO store = storeApi.storeBriefByChannelId(accountId);
            if (store != null) {
                channel.setStoreName(store.getName());
                channel.setStoreUrl(store.getLogo());
            }
        }
        return TransferUtils.transfer(accountAggRes, AppAccountRes.class);
    }

    /**
     * 解析主账号身份(identityList csv 首个身份)
     *
     * @param main 主账号
     * @return 主账号身份
     */
    private Identity resolveMainIdentity(AccountVO main) {
        String csv = main.getIdentityList();
        ThrowsException.isTrue(StrUtil.isBlank(csv), AccountErrorCode.NOT_AVAIL_ROLE);
        Long code = Long.valueOf(StrUtil.split(csv, ",").get(0));
        Identity identity = Identity.getByCode(code);
        ThrowsException.isTrue(identity == null, AccountErrorCode.NOT_AVAIL_ROLE);
        return identity;
    }

    /**
     * 校验改绑手机号未被同端其他账号占用
     *
     * @param sub      待修改子账号
     * @param newPhone 新手机号, 为空或与当前值相同时跳过校验
     * @throws BusinessException 手机号已被占用
     */
    private void assertPhoneNotOccupied(AccountVO sub, String newPhone) {
        if (StrUtil.isBlank(newPhone) || newPhone.equals(sub.getPhone())) {
            return;
        }
        AccountQuery phoneQuery = new AccountQuery();
        phoneQuery.setClient(sub.getClient());
        phoneQuery.setPhone(newPhone);
        boolean occupied = accountRepository.accountList(phoneQuery).stream()
                .anyMatch(account -> !Objects.equals(account.getId(), sub.getId()));
        ThrowsException.isTrue(occupied, AccountErrorCode.EXIST_USERNAME);
    }

    /**
     * 子账号归属校验: 必属当前登录主账号且同端
     *
     * @param subId 子账号id
     * @return 校验通过的子账号
     */
    private AccountVO assertSubOwnership(Long subId) {
        AccountEnum.Client client = SecurityUtils.getClient();
        Long mainId = SecurityUtils.getAccountId();
        // client 隔离 + 存在校验
        AccountVO sub = accountDomain.account(client, subId);
        ThrowsException.isTrue(sub.getMainAccountId() == null || !sub.getMainAccountId().equals(mainId), BaseErrorCode.CUSTOM, "非本主账号的子账号, 禁止操作");
        return sub;
    }


}
