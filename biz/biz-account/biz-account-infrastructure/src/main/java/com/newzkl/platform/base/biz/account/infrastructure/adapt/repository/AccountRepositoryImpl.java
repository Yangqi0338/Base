package com.newzkl.platform.base.biz.account.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.infrastructure.dao.AccountDAO;
import com.newzkl.platform.base.biz.account.infrastructure.entity.AccountDO;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.req.ChildStructureReq;
import com.newzkl.platform.base.biz.account.model.vo.AccountStructureVO;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.redis.model.req.VerificationCodeReq;
import com.newzkl.platform.base.common.core.redis.utils.SmsMethod;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author muc_fang
 * @Description:
 
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class AccountRepositoryImpl extends RepositorySupport implements AccountRepository {

    private final AccountDAO accountDAO;

    @Override
    public Long findId(AccountQuery accountQuery) {
        return findOneField(accountDAO, accountDAO.getLw(accountQuery), AccountDO::getId);
    }

    @Override
    public List<Long> findIdList(AccountQuery accountQuery) {
        return listIds(accountDAO, accountDAO.getLw(accountQuery));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean destroy(AccountVO accountVO, AccountEnum.Identity identity) {
        // 移除角色
        String roleIdStr = accountVO.getIdentityList();
        List<String> roleIdList = StrUtil.split(roleIdStr, ",");
        CollUtil.removeAny(roleIdList, identity.getCodeStr());

        // 若新旧一样,说明没角色可移除
        String newRoleIdStr = CollUtil.join(roleIdList, ",");
        ThrowsException.isTrue(newRoleIdStr.equals(roleIdStr), AccountErrorCode.NOT_OPEN_ROLE);
        // 若没有角色了,直接注销
        if (StrUtil.isBlank(newRoleIdStr)) {
            accountVO.setUsername(accountVO.getId().toString());
            accountVO.setState(AccountEnum.State.DESTROY);
            accountVO.setCancelTime(LocalDateTime.now());
        } else {
            accountVO.setIdentityList(newRoleIdStr);
        }
        return accountEdit(accountVO, null);
    }

    @Override
    public List<AccountStructureVO> findScopeSubAccountStructure(Long accountId) {
        ChildStructureReq req = new ChildStructureReq();
        req.setPid(accountId);
        return accountDAO.findScopeSubAccountStructure(accountId);
    }

    @Override
    public Long selectCount(AccountQuery query) {
        return accountDAO.selectCount(accountDAO.getLw(query));
    }

    @Override
    public Long accountSave(AccountVO account) {
        // 无父账号(顶层主账号): 祖先链含虚拟根 0; mainAccountId 兜底 0
        if (account.getPid() == null || account.getPid() == 0) {
            if (StrUtil.isBlank(account.getPidList())) {
                account.setPidList("0,");
            }
            if (account.getMainAccountId() == null) {
                account.setMainAccountId(0L);
            }
        }
        AccountDO entity = TransferUtils.transfer(account, AccountDO::new);
        accountDAO.insert(entity);
        return entity.getId();
    }

    @Override
    public void accountDelete(List<Long> idList) {
        AccountQuery accountQuery = new AccountQuery();
        accountQuery.setIdList(idList);
        accountDAO.deleteByIds(idList);
    }

    @Override
    public boolean accountEdit(AccountVO account, AccountQuery query) {
        if (account == null) return false;
        AccountDO accountDO = TransferUtils.transfer(account, AccountDO::new);
        // 无查询条件直接使用id更新
        if (query == null) {
            query = new AccountQuery();
            query.setId(account.getId());
            query.setClient(account.getClient());
        }
        return accountDAO.update(accountDO, accountDAO.getLw(query)) > 0;
    }

    @Override
    public AccountVO account(AccountEnum.Client client, Long id) {
        AccountQuery query = new AccountQuery();
        query.setClient(client);
        query.setId(id);
        return account(query);
    }

    @Override
    public AccountVO account(AccountQuery query) {
        AccountDO accountDO = accountDAO.selectOne(accountDAO.getLw(query));
        return TransferUtils.transfer(accountDO, AccountVO.class);
    }

    @Override
    public List<AccountVO> accountList(AccountQuery query) {
        List<AccountDO> accountDO = accountDAO.selectList(accountDAO.getLw(query));
        return TransferUtils.transfers(accountDO, AccountVO.class);
    }

    @Override
    public Page<AccountVO> accountPage(AccountQuery query) {
        return TransferUtils.transferPage(accountDAO.selectPage(RepositorySupport.page(query), accountDAO.getLw(query)), AccountVO::new);
    }

    @Override
    public Map<Long, Long> inviteeCountMap(List<Long> inviterAccountIdList) {
        if (CollUtil.isEmpty(inviterAccountIdList)) {
            return Map.of();
        }
        QueryWrapper<AccountDO> wrapper = new QueryWrapper<AccountDO>()
                .select("invite_account_id", "COUNT(*) AS cnt")
                .in("invite_account_id", inviterAccountIdList)
                .groupBy("invite_account_id");
        List<Map<String, Object>> rows = accountDAO.selectMaps(wrapper);
        Map<Long, Long> countMap = new HashMap<>(rows.size());
        for (Map<String, Object> row : rows) {
            Object inviterId = row.get("invite_account_id");
            Object cnt = row.get("cnt");
            if (Objects.nonNull(inviterId) && Objects.nonNull(cnt)) {
                countMap.put(Long.valueOf(inviterId.toString()), Long.valueOf(cnt.toString()));
            }
        }
        return countMap;
    }

    @Override
    public <T> List<T> listObj(AccountQuery query, Class<T> clazz) {
        return list(accountDAO, accountDAO.getLw(query), clazz);
    }

    @Override
    public <T> Page<T> pageObj(AccountQuery query, Class<T> clazz) {
        return page(accountDAO, query, accountDAO.getLw(query), clazz);
    }

    @Override
    public <T> T getOne(AccountQuery query, Class<T> clazz) {
        return getOne(accountDAO, accountDAO.getLw(query), clazz);
    }

    @Override
    public int accountCountByQuery(AccountQuery accountQuery) {
//        return accountDAO.countByQuery(accountQuery);
        return 0;
    }

    @Override
    public void verificationCode(VerificationCodeReq verificationCodeReq) {
        boolean isRight = SmsMethod.verificationCode(verificationCodeReq);
        ThrowsException.isFalse(isRight, AccountErrorCode.CODE_ERROR);
    }

}
