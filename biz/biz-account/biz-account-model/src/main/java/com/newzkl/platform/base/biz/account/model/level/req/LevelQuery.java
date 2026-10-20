package com.newzkl.platform.base.biz.account.model.level.req;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 等级查询入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LevelQuery extends BizPageQuery {

    /**
     * 身份
     */
    private AccountEnum.Identity type;

    /**
     * 等级值
     */
    private Integer value;
}
