package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 套餐购买记录写入请求
 *
 * <p>免费、余额与三方支付下单路径共用, 购买单号与购买人昵称由调用方在下单时确定</p>
 */
@Data
public class PackagePurchaseRecordReq implements Serializable {

    private static final long serialVersionUID = 1L;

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
     * @ext 允许为空, 为空时仍写入记录, 不阻断购买
     */
    private String nickname;

    /**
     * 购买价格
     */
    private Money purchasePrice;

    /**
     * 购买单号
     * @ext 有支付单时与支付单 orderNo 一致, 免费购买为系统生成的请求号
     */
    private String purchaseNo;
}
