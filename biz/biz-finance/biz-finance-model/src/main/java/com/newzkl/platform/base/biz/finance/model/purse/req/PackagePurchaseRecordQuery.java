package com.newzkl.platform.base.biz.finance.model.purse.req;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;

import java.util.List;

/**
 * 套餐购买记录分页查询
 *
 * <p>平台端可跨账号查询, 非平台端由接口层覆盖为当前登录账号</p>
 */
@Data
public class PackagePurchaseRecordQuery extends BizPageQuery {

    /**
     * 套餐类型
     */
    private PackageEnum.Type packageType;

    /**
     * 套餐ID列表
     */
    private List<Long> packageIdList;

    /**
     * 客户类型
     * @ext 非平台端未传时按当前登录身份补全
     */
    private PurseEnum.User accountType;

    /**
     * 购买人昵称
     */
    private String nickname;

    public Long getPackageId() {
        return CollUtil.getFirst(packageIdList);
    }

    public void setPackageId(Long packageId) {
        this.packageIdList = doWrapperList(packageIdList, packageId);
    }
}
