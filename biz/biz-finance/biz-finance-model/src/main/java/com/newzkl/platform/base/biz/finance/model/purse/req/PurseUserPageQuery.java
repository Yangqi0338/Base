package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 余额与 CCI币账户用户列表分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PurseUserPageQuery extends BizPageQuery {

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 会员昵称
     */
    private String nickname;
}
