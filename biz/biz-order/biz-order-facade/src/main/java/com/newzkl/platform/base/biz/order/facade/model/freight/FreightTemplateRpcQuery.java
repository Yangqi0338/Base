package com.newzkl.platform.base.biz.order.facade.model.freight;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 运费模板 RPC 查询
 *
 * @author KC
 */
@Data
public class FreightTemplateRpcQuery implements Serializable {

    /**
     * 模板主键列表
     */
    private List<Long> ids;

    public static FreightTemplateRpcQuery of(List<Long> ids) {
        FreightTemplateRpcQuery q = new FreightTemplateRpcQuery();
        q.ids = ids;
        return q;
    }
}
