package com.newzkl.platform.base.biz.finance.model.purse.req;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import java.util.List;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * @author niu
 * @description: 客户账户查询
 * @date 2023/12/18 15:47
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AccountPurseQuery extends BizPageQuery {

    /**
     * 客户类型
     */
    private PurseEnum.User accountType;

    /**
     * 账户类型
     */
    private List<PurseEnum.Type> purseTypeList;

    public PurseEnum.Type getPurseType() {
        return CollUtil.getFirst(purseTypeList);
    }

    public void setPurseType(PurseEnum.Type purseType) {
        this.purseTypeList = doWrapperList(purseTypeList, purseType);
    }

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "purse_type", "ASC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
