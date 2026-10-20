package com.newzkl.platform.base.biz.goods.model.goods.query.virtual;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.auth.OauthIdentity;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

/**
 * 席位套餐分页查询
 */
@Data
public class SeatPackageQuery extends PageQuery {

    /**
     * 查询内容
     * @ext 匹配套餐名称/ID
     */
    private String searchContent;

    /**
     * 状态
     */
    private CommonEnum.YesOrNo state;

    /**
     * 角色
     */
    @OauthIdentity
    private AccountEnum.Identity identity;

    /**
     * 是否按主键倒序
     * @ext 列表口径传 true; 为 null/false 时沿用分页口径排序(平台身份不排序, 其余按 seat_num 升序)
     */
    private Boolean idDesc;

}
