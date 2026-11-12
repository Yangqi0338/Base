package com.newzkl.platform.base.biz.goods.model.goods.req.spu;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuSaleAttributeVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

/**
 * sku
 *
 * <p>继承 {@code BaseDTO} 承接 id/creatorId/executor/createTime/updateTime,
 * 使 DO → DTO → VO 两跳转换不丢审计字段</p>
 *
 * @author fang
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SkuReq extends BaseDTO {
     /**
      * 外部商品编码
      */
     private String itemCode;
     /**
      * 临时ID
      */
     private Long tempId;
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
     * 商品销售属性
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
     * 建议零售价(to c)
     */
    private Money unitPrice;
     /**
      * 外部SkuId
      */
     private String outSkuId;
     /**
      * 完整展示名 = spuName + '-' + name (计算字段)
      */
     private String fullName;
     /**
      * 起购数量
      */
     private Integer buyStartQty;
     /**
      * 账号ID(归属供应商)
      */
     private Long accountId;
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
      * 归属身份
      */
     private String identity;

    /**
     * 追加: 扩展字段
     */
    private SkuExpandVO expand;
}
