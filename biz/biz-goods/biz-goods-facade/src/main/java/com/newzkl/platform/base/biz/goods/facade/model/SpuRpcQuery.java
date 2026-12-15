package com.newzkl.platform.base.biz.goods.facade.model;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.facade.FacadePageQuery;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.io.Serializable;
import java.util.List;

/**
* spu
* @author fang
*/
@EqualsAndHashCode(callSuper = true)
@Data
public class SpuRpcQuery extends FacadePageQuery implements Serializable {

    /**
     * 所属平台分类集合
     */
    private List<Long> categoryIdList;

    /**
    * 名称 (查询)
    */
    private String name;
    /**
     * 状态
     */
    private List<SpuEnum.State> stateList;
    /**
     * 审批状态
     */
    private List<AuditEnum.State> auditStateList;

    /**
     * 平台审核状态
     */
    private CommonEnum.YesOrNo platformAuditFlag;

    public void setCategoryId(Long categoryId) {
        this.categoryIdList = doWrapperList(categoryIdList, categoryId);
    }
    /**
     * 零售价起始
     */
    private Money salePriceStart;
    /**
     * 零售价结束
     */
    private Money salePriceEnd;

    public void setState(SpuEnum.State state) {
        this.stateList = doWrapperList(stateList, state);
    }

    public void setAuditState(AuditEnum.State auditState) {
        this.auditStateList = doWrapperList(auditStateList, auditState);
    }

    @AllArgsConstructor
    @Getter
    public enum SpuSortType implements SortField {
        /** 采购价 */
        SALE_PRICE(5, "sale_price"),
        ;
        private final Integer code;
        private final String field;
    }
}
