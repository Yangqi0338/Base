package com.newzkl.platform.base.biz.market.model.query.market;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

/**
 * 通用套餐分页查询
 */
@Data
public class VirtualPackageQuery extends PageQuery {

    /**
     * 查询内容
     * @ext 精确匹配套餐编码, 模糊匹配套餐名称
     */
    private String searchContent;

    /**
     * 套餐类型
     */
    private PackageEnum.Type packageType;

    /**
     * 关联权益等级ID
     */
    private Long levelId;

    /**
     * 状态
     */
    private CommonEnum.YesOrNo state;

    /**
     * 角色
     * @ext 仅可售查询由控制器注入; 平台分页不注入, 避免平台身份误命中可售范围过滤
     */
    private AccountEnum.Identity identity;

    /**
     * 当前账号ID
     * @ext 仅可售查询由控制器注入, 用于统计当前账号已购次数
     */
    private Long accountId;
}
