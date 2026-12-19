package com.newzkl.platform.base.biz.finance.domain.purse.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountTripartitePurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.BankCardBindReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.BankCardVO;

import java.util.List;

/**
 * 三方账户
 *
 * <p>记录类型分两类: 汇付开户(汇付链路落库, data_type=1)与会员绑定银行卡(data_type=2);
 * 绑定银行卡为纯落库, 无三方交互</p>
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
     * 会员绑定银行卡
     *
     * <p>卡号/银行名称/预留手机号组装进 commit_info, 同时回填 bank_no/bank_name 列, 纯 insert;
     * 该会员首张绑卡自动设为默认卡</p>
     *
     * @param req 绑卡入参
     * @param accountId 会员账号id
     */
    void bindBankCard(BankCardBindReq req, Long accountId);

    /**
     * 查询会员绑定的银行卡列表
     *
     * @param accountId 会员账号id
     * @return 绑定银行卡列表, 未绑卡返回空集合
     */
    List<BankCardVO> queryBankCardList(Long accountId);

    /**
     * 设置默认银行卡
     *
     * <p>单默认语义: 事务内先清该会员旧默认标记, 再将指定卡号置为默认;
     * 卡号不存在或已解绑抛业务异常并回滚清除动作</p>
     *
     * @param cardNo    银行卡号
     * @param accountId 会员账号id
     * @throws BusinessException 卡号不在该会员已绑定卡中时抛出
     */
    void setDefaultBankCard(String cardNo, Long accountId);

    /**
     * 查询汇付开户记录
     *
     * <p>仅取记录类型为汇付开户的记录, 避免与会员绑卡记录混淆, 无记录返回 null</p>
     *
     * @param accountId 账号id
     * @return 汇付开户记录
     */
    AccountTripartitePurseVO queryOpenAccount(Long accountId);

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
