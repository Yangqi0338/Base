package com.newzkl.platform.base.biz.supplier.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 供应商扩展信息
 *
 * <p>对应 {@code supplier.ext} JSON 列，承载不属于入驻主数据列语义的补充字段。</p>
 *
 * @author KC
 */
@Data
public class SupplierExt implements Serializable {

    /**
     * 最近一次提交审核时间
     *
     * <p>供应商每次提交入驻申请时覆盖，与记录创建时间 {@code createTime} 区分。</p>
     */
    private LocalDateTime applyTime;
}
