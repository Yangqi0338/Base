package com.newzkl.platform.base.biz.finance.model.purse.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 套餐购买记录出参
 *
 * <p>查询只返回购买成功记录, 购买时间取记录创建时间</p>
 */
@Data
public class PackagePurchaseRecordVO extends BaseRes {

    /**
     * 套餐ID
     */
    private Long packageId;

    /**
     * 套餐名称快照
     */
    private String packageName;

    /**
     * 套餐类型
     */
    private PackageEnum.Type packageType;

    /**
     * 购买人ID
     */
    private Long accountId;

    /**
     * 购买人客户类型
     */
    private PurseEnum.User accountType;

    /**
     * 购买人昵称快照
     */
    private String nickname;

    /**
     * 购买价格
     */
    private Money purchasePrice;

    /**
     * 购买单号
     */
    private String purchaseNo;

    /**
     * 记录状态
     */
    private PaymentEnum.PayState state;

    public LocalDateTime getPurchaseTime() {
        return createTime;
    }
}
