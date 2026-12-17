package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台钱包用户列表分页查询
 *
 * <p>平台钱包汇总接口下的用户明细列表: 按钱包科目分页查开户账户,
 * 每行回填累计结算金额 (已入账分佣合计) 与可提现金额 (账户余额)</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformPurseUserQuery extends BizPageQuery {

    /**
     * 钱包科目
     * @ext 平台端用户列表仅支持余额(15)/CCI(14)两科目, 其余科目 domain 层拒绝
     */
    @NotNull
    private PurseEnum.Type purseType;
}
