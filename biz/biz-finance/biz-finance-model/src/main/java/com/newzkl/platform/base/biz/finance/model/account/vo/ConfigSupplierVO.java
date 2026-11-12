package com.newzkl.platform.base.biz.finance.model.account.vo;

import com.newzkl.platform.base.common.ddd.facade.SupplierConfigVO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商配置
 *
 * <p>字段契约由 {@link SupplierConfigVO} 统一定义, 本类仅作为财务域历史引用入口保留</p>
 *
 * @author niu
 * @date 2025-08-25 12:00:53
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ConfigSupplierVO extends SupplierConfigVO {
}
