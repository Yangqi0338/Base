package com.newzkl.platform.base.biz.finance.domain.purse.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountTripartitePurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;

/**
 * 三方账户
 *
 * <p>只增不查不维护: 仅保留汇付开户成功后的落库, 查询与状态维护均已下线。</p>
 *
 * @author niu
 * @date 2023/12/20 14:20
 */
public interface TripartitePurseDomain {

    /**
     * 添加三方账户 (汇付开户成功后落库)
     *
     * @param accountTripartitePurse
     */
    void addAccountTripartitePurse(AccountTripartitePurseVO accountTripartitePurse);

    /**
     * 三方账号信息
     * */
    AccountTripartitePurseVO detail(Long accountId);

    /**
     * 分页查询三方账户
     *
     * @param query 查询条件
     * @return 三方账户分页
     */
    Page<AccountTripartitePurseVO> queryPage(AccountTripartitePurseQuery query);
}
