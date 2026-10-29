package com.newzkl.platform.base.biz.account.model.pack.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;

/**
 * 入会礼包商品分页查询
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PackGoodsQuery extends BizPageQuery {

    /**
     * 类型列表
     */
    private List<AccountEnum.Identity> typeList;

    public void setType(AccountEnum.Identity type) {
        this.typeList = doWrapperList(typeList, type);
    }

    /**
     * 礼包等级
     */
    private Integer level;

    /**
     * 礼包名称（模糊匹配）
     */
    private String name;

    /**
     * 状态
     * @ext 0 下架 1 上架
     */
    private CommonEnum.YesOrNo state;

    /**
     * 是否初始化查询
     * @ext true 跳过角色分流
     */
    private Boolean isInit;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序: update_time 倒序
         */
        DEFAULT(-1, "update_time"),
        ;

        /** 排序编码 */
        private final Integer code;
        /** 排序字段 */
        private final String field;
    }
}
