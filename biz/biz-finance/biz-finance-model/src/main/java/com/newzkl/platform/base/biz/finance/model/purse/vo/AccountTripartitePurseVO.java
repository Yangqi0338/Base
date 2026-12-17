package com.newzkl.platform.base.biz.finance.model.purse.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author niu
 * @description: 客户三方账户
 * @date 2023/12/20 14:29
 */
@Data
public class AccountTripartitePurseVO extends BaseRes {

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 客户姓名
     */
    private String accountName;

    /**
     * 三方用户id
     */
    private String oidUserNo;

    /**
     * 三方申请id
     */
    private String oidApplySeqNo;

    /**
     * 状态
     */
    private PurseEnum.TripartitePurchaseStatus userStatus;

    /**
     * 金额
     */
    private Money amount;

    /**
     * 备注
     */
    private String remark;

    /**
     * 类型
     */
    private PurseEnum.TripartitePurchasePlatform accountType;

    /**
     * 记录类型（对应 account_tripartite_purse.data_type, 1 汇付开户 2 绑定银行卡）
     */
    private PurseEnum.TripartitePurseDataType dataType;

    /**
     * 等级
     */
    private String accountLevel;


    /**
     * 银行名称（源 account_tripartite_purse.bank_name）
     */
    private String bankName;

    /**
     * 银行卡号
     */
    private String bankNo;

    /**
     * 资料信息
     */
    private String commitInfo;

    /**
     * 默认银行卡标记
     */
    private CommonEnum.YesOrNo isDefault;

    /**
     * 开户资料影像 (出参经 @JsonUnwrapped 平展为顶层字段)
     */
    @JsonUnwrapped
    private ThirdPartyPurseExt thirdPartyPurseExt;

    public LocalDateTime getTime() {
        return createTime;
    }
}
