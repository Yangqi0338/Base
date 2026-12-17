package com.newzkl.platform.base.biz.finance.model.purse.vo;

import lombok.Data;

/**
 * 绑定银行卡资料信息
 *
 * <p>会员绑卡记录序列化进 account_tripartite_purse.commit_info 的载体, 与汇付链路 CommitInfoExt 独立</p>
 *
 * @author noah
 */
@Data
public class BankCardCommitInfoExt {

    /**
     * 银行卡号
     */
    private String cardNo;

    /**
     * 银行名称
     */
    private String bankName;

    /**
     * 预留手机号
     */
    private String cardMobile;

}
