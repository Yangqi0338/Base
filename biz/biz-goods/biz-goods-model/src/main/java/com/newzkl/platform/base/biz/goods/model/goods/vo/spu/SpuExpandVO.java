package com.newzkl.platform.base.biz.goods.model.goods.vo.spu;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * spu 扩展字段
 *
 * <p>承载由分类/品牌/账号/SKU 聚合而来的扩展字段</p>
 *
 * @author KC
 */
@Data
public class SpuExpandVO implements Serializable {
    /**
     * 所属平台分类名称完整
     */
    private String categoryName;
    /**
     * 品牌名称
     */
    private String brandName;
    /**
     * 账号名称 (创建/修改时按 account 快照, 读侧直接回显; 账号改名需重新保存商品才同步)
     */
    private String accountName;
    /**
     * 虚拟销量 (创建时按订单配置区间随机生成)
     *
     * <p>TODO(virtual-sale): 仅保留存储/生成流程；查询出参保持现状，后续统一清理。</p>
     */
    private Integer virtualSaleNum;
    /**
     * 市场价起始
     */
    private Money marketPriceBegan;
    /**
     * 市场价结束
     */
    private Money marketPriceEnd;
    /**
     * 销售价起始
     */
    private Money salePriceBegan;
    /**
     * 销售价结束
     */
    private Money salePriceEnd;
    /**
     * 供货价起始
     */
    private Money supplierPriceBegan;
    /**
     * 供货价结束
     */
    private Money supplierPriceEnd;
    /**
     * 建议零售价起始
     */
    private Money unitPriceBegan;
    /**
     * 建议零售价结束
     */
    private Money unitPriceEnd;
}
