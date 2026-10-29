package com.newzkl.platform.base.biz.finance.model.purse.req;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;


/**
 * 三方提现记录查询
 *
 * @author niu
 * @date 2024/1/5 18:40
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class TripartiteWithdrawRecordQuery extends BizPageQuery {

    /**
     * 提现记录主键
     *
     * <p>仅更新提现状态时赋值, 作为主键精确匹配条件; 不参与接口入参绑定。</p>
     */
    @JsonIgnore
    private Long withdrawId;

    /**
     * 提现状态
     *
     * <p>仅更新提现状态时赋值: 非空且非 SUCCESS 时 getLw 追加 {@code state = AUDITING} 条件;
     * 列表查询不赋值, 也不参与接口入参绑定。</p>
     */
    @JsonIgnore
    private AuditEnum.WithdrawSate state;

}
