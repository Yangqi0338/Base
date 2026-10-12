package com.newzkl.platform.base.biz.store.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.store.model.vo.distribution.StoreGoodsInfoVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseCreatorDO;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;

/**
 * @author 
 * 铺货列表
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class StoreGoodsDO extends BaseDO {
    /**
     * 铺货表SPU ID
     */
    @Index
    private Long goodsId;
    /**
     * spu.id
     */
    @Index
    private Long spuId;
    /**
     * skuId
     */
    @Index
    private Long skuId;
    /**
     * 数据类型
     *
     * @ext 0：商品  1：sku
     */
    private StoreGoodsEnum.Type dataType;
    /**
     * 销售价
     *
     * @ext 金额(分)
     */
    private Money sellPrice;
    /**
     * 销量
     */
    @ColumnDefault("0")
    private Integer sellNum;
    /** 虚拟销量，创建时随机初始化为 0~1000 */
    private Integer virtualSaleNum;
    /**
     * 门店id
     */
    @Index
    private Long storeId;
    /**
     * 商品状态
     */
    @Index
    private StoreGoodsEnum.State goodsState;
    /**
     * 渠道商id
     */
    @Index
    private Long channelId;
    /**
     * 零售价
     */
    private Money unitPrice;
    /**
     * 供货价
     */
    private Money supplierPrice;
    /**
     * 商品信息
     */
    @JsonSerializable
    private StoreGoodsInfoVO goodsInfo;
    /**
     * 是否需要更新
     */
    private CommonEnum.YesOrNo needUpdate;
    /**
     * 推荐时间
     */
    private LocalDateTime recommendationTime;
    /**
     * 上架时间
     */
    private LocalDateTime upTime;
}
