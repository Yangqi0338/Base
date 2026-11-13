package com.newzkl.platform.base.biz.finance.model.purse.req;


import com.newzkl.platform.base.biz.finance.model.purse.vo.TermAmountVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 账户变动记录请求
 *
 * @author niu
 * @date 2023/12/23 16:53
 */
@Data
public class AccountPurseAlterRecordReq implements Serializable {

    /**
     * 用户id
     */
    private Long accountId;

    /**
     * 账户类型
     */
    private PurseEnum.Type purseType;

    /**
     * 客户类型
     */
    private PurseEnum.User accountType;

    /**
     * 金额
     */
    private Money amount;

    /**
     * 账号修改类型
     */
    private PurseEnum.AlterType alterType;

    /**
     * 数值关联主键 (如套餐 ID)
     */
    private Long joinRecordId;

    /**
     * 字符串关联键 (如支付单号 tradeNo), 与 joinRecordId 互补:
     * Payment 对外主键是字符串业务单号, 塞不进数值列, 故另立此键
     */
    private String joinRecordKey;

    /**
     * 备注
     */
    private String remark;

    /**
     * 过期时间
     */
    private TermAmountVO expire;
}
