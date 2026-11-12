package com.newzkl.platform.base.biz.goods.model.goods.query.virtual;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PackageEnum;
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
     * 状态
     */
    private CommonEnum.YesOrNo state;

    /**
     * 角色
     * @ext 仅可售查询由控制器注入; 平台分页不注入, 避免平台身份误命中可售范围过滤
     */
    private AccountEnum.Identity identity;

    /**
     * 是否按主键倒序
     */
    private Boolean idDesc;
}
