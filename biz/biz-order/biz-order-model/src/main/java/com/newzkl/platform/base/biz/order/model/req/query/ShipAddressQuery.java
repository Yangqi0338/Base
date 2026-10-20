package com.newzkl.platform.base.biz.order.model.req.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 收货地址查询入参
 *
 * <p>{@code id} / {@code idList} / {@code accountId} 字段由父类 {@code BizPageQuery} 提供, 此处不重复声明。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ShipAddressQuery extends BizPageQuery {

    /**
     * 角色类型 ID
     */
    private AccountEnum.Identity identity;

    /**
     * 是否默认地址; 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo isDefault;

    /**
     * 需排除的地址主键（内部字段，不参与接口绑定）
     */
    @JsonIgnore
    private Long notId;
}
