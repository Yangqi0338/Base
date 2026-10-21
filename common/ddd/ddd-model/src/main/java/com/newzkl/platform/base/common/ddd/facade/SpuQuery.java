package com.newzkl.platform.base.common.ddd.facade;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.io.Serializable;
import java.util.Arrays;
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

    public AuditEnum.State getAuditState() {
        return CollUtil.getFirst(auditStateList);
    }

    public void setAuditState(AuditEnum.State auditState) {
        this.auditStateList = doWrapperList(auditStateList, auditState);
    }

    @AllArgsConstructor
    @Getter
    public enum SpuSortType implements SortField {
        /** 默认 */
        DEFAULT(1, "id"),
        /**
         * 销量 (真实+虚拟)
         *
         * <p>真实销量列为 {@code spu.sell_num} (旧迁移 V1_0_0_261008092601000 已由 sale_num 改名);
         * 虚拟销量在 Base 无独立列, 落 {@code spu.expand} JSON, 故用 JSON 取值叠加。
         * 旧表达式 {@code (sale_num + virtual_sale_num)} 的两列均已不存在, 直接使用会 SQL 报错。</p>
         */
        SALE_NUM(2, "(sell_num + IFNULL(CAST(JSON_UNQUOTE(JSON_EXTRACT(expand, '$.virtualSaleNum')) AS SIGNED), 0))"),
        /** 供应商价格 */
        SUPPLIER_PRICE(3, "supply_price"),
        /** 利润 */
        PROFIT(4, "(unit_price - sale_price)"),
        ;

        private final Integer code;
        private final String field;

        @Override
        public String getField(Integer code) {
            return Arrays.stream(SpuSortType.values()).filter(item -> item.getCode().equals(code)).findFirst()
                    .map(SpuSortType::getField).orElse(null);
        }
    }
}
