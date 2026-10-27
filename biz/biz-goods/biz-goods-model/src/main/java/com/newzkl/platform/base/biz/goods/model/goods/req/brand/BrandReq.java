package com.newzkl.platform.base.biz.goods.model.goods.req.brand;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 品牌
 *
 * @author fang
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class BrandReq extends BaseReq {
    /**
     * 添加人
     */
    private Long accountId;
    /**
     * 名称
     */
    @NotBlank
    private String name;
    /**
     * LOGO
     */
    @NotBlank
    private String logo;
    /**
     * 已绑定的分类 ID 集合
     *
     * <p>bindBrand 走此字段整存整取; 品牌新增/编辑常规流程不传, 传 null 时
     * updateById 按 NOT_NULL 策略忽略该列</p>
     */
    private List<Long> categoryIdList;
}