package com.newzkl.platform.base.biz.sys.model.dict.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 字典分页查询
 *
 * @author fang
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class DictQuery extends BizPageQuery {

    /**
     * 字典编码 (查询)
     */
    private Long code;

}
