package com.newzkl.platform.base.biz.goods.model.goods.query;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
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
public class SpuQuery extends BizPageQuery implements Serializable {

    /**
     * 关联类型
     */
    private AccountEnum.Identity identity;

    /**
     * 编码列表
     */
    private List<String> codeList;

    /**
     * 所属平台分类集合
     */
    private List<Long> categoryIdList;

    /**
    * 名称 (查询)
    */
    private String name;
    /**
    * 标题 (查询)
    */
    private String title;
    /**
     * 发货时效类型
    */
    private SpuEnum.DeliverTimeType deliverTimeType;
    /**
     * 状态
     */
    private List<SpuEnum.State> stateList;

    /**
    * 品牌id (查询)
    */
    private Long brandId;
    /**
    * 运费模板id (查询)
    */
    private Long freightTemplateId;
    /**
     * 审批状态
     */
    private List<AuditEnum.State> auditStateList;

    /**
     * 平台审核状态
     */
    private CommonEnum.YesOrNo platformAuditFlag;
    /**
     * 渠道类型
     */
    private SpuEnum.ChannelType channelType;

    public void setCode(String code) {
        this.codeList = doWrapperList(codeList, code);
    }

    public void setCategoryId(Long categoryId) {
        this.categoryIdList = doWrapperList(categoryIdList, categoryId);
    }

    public SpuEnum.State getState() {
        return CollUtil.getFirst(stateList);
    }

    /**
     * 冗余: 账号名称
     */
    private String accountName;
    /**
     * 供货价起始
     */
    private Money supplyPriceStart;
    /**
     * 供货价结束
     */
    private Money supplyPriceEnd;
    /**
     * 零售价起始
     */
    private Money salePriceStart;
    /**
     * 零售价结束
     */
    private Money salePriceEnd;
    /**
     * 利润起始
     */
    private Money profitStart;
    /**
     * 利润结束
     */
    private Money profitEnd;

    public void setState(SpuEnum.State state) {
        this.stateList = doWrapperList(stateList, state);
    }
    /**
     * 外部供应链商品ID
     */
    private String outSpuId;

    /** 直接供货平台，区别于 SKU 的价格渠道。 */
    private PlatformTypeEnum platformType;

    public AuditEnum.State getAuditState() {
        return CollUtil.getFirst(auditStateList);
    }

    public void setAuditState(AuditEnum.State auditState) {
        this.auditStateList = doWrapperList(auditStateList, auditState);
    }

    @AllArgsConstructor
    @Getter
    public enum SpuSortType implements SortField {
        /** 默认, 主键倒序 */
        DEFAULT(1, "id", "DESC"),
        /** 销量 */
        SALE_NUM(2, "sell_num", null),
        /** 供应商价格, 默认升序 */
        SUPPLIER_PRICE(3, "supply_price", "ASC"),
        /** 利润 */
        PROFIT(4, "(unit_price - sale_price)", null),
        /** 采购价 */
        SALE_PRICE(5, "sale_price", null),
        ;
        private final Integer code;
        private final String field;
        private final String mode;
    }
}
