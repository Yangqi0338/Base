package com.newzkl.platform.base.biz.finance.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.finance.model.purse.vo.ThirdPartyPurseExt;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.RawJsonStringTypeHandler;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * @author 三方账户信息
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class AccountTripartitePurseDO extends BaseDO {
    /**
     * 客户id
     */
    @Index
    private Long accountId;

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
     * 账户姓名
     */
    private String accountName;

    /**
     * 三方账户余额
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
     * 记录类型
     *
     * @ext 1 汇付开户(存量默认) 2 绑定银行卡
     */
    private PurseEnum.TripartitePurseDataType dataType;

    /**
     * 银行名称（源 account_tripartite_purse.bank_name 列）
     */
    private String bankName;

    /**
     * 银行卡号
     */
    private String bankNo;

    /**
     * 资料信息
     */
    @JsonSerializable(typeHandler = RawJsonStringTypeHandler.class)
    private String commitInfo;

    /**
     * 默认银行卡标记
     *
     * @ext 仅记录类型为绑定银行卡的记录有语义, 每账号至多一张为 YES; 设新默认前先清旧标记
     */
    @ColumnNotNull(true)
    @ColumnDefault("0")
    private CommonEnum.YesOrNo isDefault;

    /**
     * 开户资料影像
     */
    @JsonSerializable
    private ThirdPartyPurseExt purseExt;
}