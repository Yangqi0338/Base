package com.newzkl.platform.base.biz.account.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 供应商扩展信息
 *
 * <p>对应 {@code supplier.ext} JSON 列, 承载不属于入驻主数据列语义的补充字段;
 * 出参侧以 {@code @JsonUnwrapped} 平展, 前端按顶层键读取</p>
 *
 * @author KC
 */
@Data
public class SupplierExt {

    /**
     * 最近一次提交审核时间
     *
     * <p>供应商每次提交入驻申请时覆盖为本机当前时间。与 {@code createTime} 区分:
     * 后者是 supplier 记录创建时间, 可能是账号注册或后台建档时点, 不能代表申请提交时间</p>
     */
    private LocalDateTime applyTime;
}
