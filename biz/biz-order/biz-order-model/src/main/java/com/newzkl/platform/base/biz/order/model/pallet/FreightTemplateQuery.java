package com.newzkl.platform.base.biz.order.model.pallet;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 运费模板查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class FreightTemplateQuery extends BizPageQuery {
    /**
     * 名称
     */
    private String name;
    /**
     * 账号ID
     */
    private Long accountId;
}