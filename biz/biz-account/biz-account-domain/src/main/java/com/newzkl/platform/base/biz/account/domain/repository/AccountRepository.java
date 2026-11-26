package com.newzkl.platform.base.biz.account.domain.repository;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.vo.AccountStructureVO;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.common.core.redis.model.req.VerificationCodeReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.util.List;
import java.util.Map;

/**
 * @author muc_fang
 * @Description:
 
 */
public interface AccountRepository {

    /**
     * 保存账号
     *
     * @param account 账号实体
     */
    Long accountSave(AccountVO account);

    /**
     * 删除账号
     *
     * @param idList 账号ID列表
     */
    void accountDelete(List<Long> idList);

    /**
     * 编辑账号
     *
     * @param account 账号实体
     */
    boolean accountEdit(AccountVO account, AccountQuery query);

    /**
     * 查询账号
     *
     * @param client 客户端
     * @param id 账号ID
     * @return 账号VO
     */
    AccountVO account(AccountEnum.Client client, Long id);

    /**
     * 查询账号
     *
     * @param query 查询条件
     * @return 账号VO
     */
    AccountVO account(AccountQuery query);

    /**
     * 查询账号
     *
     * @param query 查询条件
     * @return 账号VO
     */
    List<AccountVO> accountList(AccountQuery query);

    /**
     * 查询账号分页
     *
     * @param query 查询条件
     * @return 账号VO
     */
    Page<AccountVO> accountPage(AccountQuery query);

    <T> List<T> listObj(AccountQuery query, Class<T> clazz);

    <T> Page<T> pageObj(AccountQuery query, Class<T> clazz);

    <T> T getOne(AccountQuery query, Class<T> clazz);

    /**
     * 按条件统计账号数量
     *
     * @param accountQuery 查询条件
     * @return 账号数量
     */
    int accountCountByQuery(AccountQuery accountQuery);

    /**
     * 根据查询条件查找账号ID
     *
     * @param accountQuery 查询条件
     * @return 账号ID
     */
    Long findId(AccountQuery accountQuery);

    /**
     * 根据查询条件查找账号ID列表
     *
     * @param accountQuery 查询条件
     * @return 账号ID
     */
    List<Long> findIdList(AccountQuery accountQuery);

    /**
     * 注销角色
     *
     * @param accountVO      账号
     * @param identity 注销角色
     */
    boolean destroy(AccountVO accountVO, AccountEnum.Identity identity);

    /**
     * 根据账号ID查询范围内子账号结构
     *
     * @param accountId 账号ID
     * @return 子账号结构列表
     */
    List<AccountStructureVO> findScopeSubAccountStructure(Long accountId);

    /**
     * 统计指定账号下的子账号数量
     *
     * @param query 账号ID
     * @return 子账号数量
     */
    Long selectCount(AccountQuery query);

    /**
     * 批量统计各账号的直邀人数
     *
     * <p>按 invite_account_id 分组计数, 供团队明细列表回填每行邀请人数</p>
     *
     * @param inviterAccountIdList 邀请人账号ID列表
     * @return 邀请人账号ID -> 直邀人数, 无被邀记录的账号不在结果中, 入参空返回空 Map
     */
    Map<Long, Long> inviteeCountMap(List<Long> inviterAccountIdList);

    void verificationCode(VerificationCodeReq verificationCodeReq);
}
