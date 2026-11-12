package com.newzkl.platform.base.biz.goods.model.goods.vo.spu;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * sku
 * @author fang
 */
@Data
public class SkuVO extends BaseRes {
     /**
      * 编码
      */
     private String code;
     /**
      * 外部商品编码
      */
     private String itemCode;
     /**
     * 图片
     */
     private String img;
     /**
     * 名称
     */
     @NotEmpty
     private String name;
     /**
     * 商品销售属性 SkuSaleAttributeVO.class的集合
     */
     @NotEmpty
     private List<SkuSaleAttributeVO> saleAttribute;
     /**
     * spuId (查询)
     */
     private Long spuId;
     /**
     * 市场价
     */
     private Money marketPrice;
     /**
     * 供货价
     */
     private Money supplyPrice;
    /**
     * 销售价(to channel)
     */
    private Money salePrice;
    /**
     * 销售价(to c)
     */
    private Money unitPrice;
     /**
      * 追加: spu状态
      */
     private Integer spuState;
     /**
      * 追加: 运费模板id (查询)
      */
     private Long freightTemplateId;
     /**
      * 完整展示名 = spuName + '-' + name
      */
     private String fullName;
     /**
      * 外部SkuId
      */
     private String outSkuId;
     /**
      * 起购数量
      */
     private Integer buyStartQty;
     /**
      * 账号ID(归属供应商)
      */
     private Long accountId;
     /**
      * 归属身份
      */
     private String identity;
     /**
      * 重量（千克）
      */
     private BigDecimal weight;
     /**
      * 体积（m³）
      */
     private BigDecimal volume;
     /**
      * 库存数量
      */
     private Integer stock;
     /**
      * 追加: 扩展字段
      */
     private SkuExpandVO expand;
}