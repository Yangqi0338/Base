package com.newzkl.platform.base.biz.finance.model.purse.vo;


import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author niu
 * @description: 账户变动记录vo
 * @date 2023/12/23 16:38
 */
@Data
public class AccountPurseAlterRecordVO extends BaseRes {

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 账户类型
     */
    private PurseEnum.Type purseType;

    /**
     * 1 进账 2 出账 财务用户类型
     * 客户类型
     */
    private PurseEnum.User accountType;

    /**
     * 账号修改类型  1 进账 2 出账
     *
     */
    private PurseEnum.AlterType alterType;

    /**
     * 分润修改类型  1 进账 2 出账
     *
     */
    private EarningsEnum.PurseAlterTypeEnum earningAlterType;

    /**
     * 金额
     */
    private Money amount;

    /**
     * 关联记录id (数值主键, 如 spuId)
     */
    private Long joinRecordId;

    /**
     * 字符串关联键 (如支付单号 tradeNo), 与 joinRecordId 互补
     */
    private String joinRecordKey;

    /**
     * 备注或记录
     */
    private String remark;

    public LocalDateTime getTime() {
        return createTime;
    }
}
