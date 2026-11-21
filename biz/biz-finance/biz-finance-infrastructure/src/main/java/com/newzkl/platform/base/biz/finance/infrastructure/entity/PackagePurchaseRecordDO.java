package com.newzkl.platform.base.biz.finance.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/**
 * 套餐购买记录(package_purchase_record)持久化对象
 *
 * <p>一笔套餐购买只保留一行, 记录状态在待支付、购买成功与已关闭之间流转</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "account_state_package", fields = {"accountId", "accountType", "state", "packageId"}),
        @TableIndex(name = "package_type", fields = {"packageType"})
})
public class PackagePurchaseRecordDO extends BaseDO {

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
}
