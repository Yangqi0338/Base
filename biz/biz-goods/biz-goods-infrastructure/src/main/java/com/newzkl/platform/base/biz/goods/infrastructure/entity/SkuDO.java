package com.newzkl.platform.base.biz.goods.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuSaleAttributeVO;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.DefaultValue;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.math.BigDecimal;
import java.util.List;

/**
* sku
* @author fang
*/
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class SkuDO extends BaseDO {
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
	private String name;
	/**
	 * spuId
	 * @ext 查询
	 */
    @Index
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
	 * 商品销售属性
	 * @ext JSON 列, 对象直传
	 */
    @JsonSerializable
	private List<SkuSaleAttributeVO> saleAttribute;
	/**
	 * 外部SkuId
	 */
	private String outSkuId;
	/**
	 * 完整展示名 = spuName + '-' + name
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
    @DefaultValue("0")
	private Integer stock;
	/**
	 * 归属身份
	 */
	private String identity;
    /**
     * 追加: 扩展字段
     * @ext JSON 列, 对象直传
     */
    @JsonSerializable
    private SkuExpandVO expand;
}