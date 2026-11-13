package com.newzkl.platform.base.biz.store.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.OldColumnName;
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
     * 商品ID
     */
    @Index
    private Long spuId;
    /**
     * 商品编码 (冗余自 spu.code)
     *
     * <p>铺货落库时写入, 商品变更同步刷新; 出参直读, 免逐行实时查 SPU。</p>
     */
    @Index
    private String spuCode;
    /**
     * skuId
     */
    @Index
    private Long skuId;
    /**
     * 数据类型
     */
    private StoreGoodsEnum.Type dataType;
    /**
     * 销售价
     */
    private Money sellPrice;

    /**
     * 销量
     *
     * <p>TODO(sales-backfill): 支付成功销量回填链路待接线。</p>
     */
    @ColumnDefault("0")
    private Integer sellNum;

    /**
     * 虚拟销量，创建时随机初始化为 0~1000
     */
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
    @OldColumnName("goodsState")
    private StoreGoodsEnum.State state;
    /**
     * 下架子状态
     *
     * <p>描述下架原因与是否允许渠道商重新上架；上架态固定为无</p>
     */
    @Index
    @ColumnDefault("0")
    private StoreGoodsEnum.SubState subState;
    /**
     * 渠道商id
     */
    @Index
    private Long channelId;
    /**
     * 选品所属市场 ID；自营选品为空或 0，市场选品写入对应市场
     */
    @Index
    private Long marketId;
    /**
     * 选品来源
     */
    private StoreGoodsEnum.Source source;
    /**
     * 选品名称
     */
    private String name;
    /**
     * SPU 分类 ID
     */
    private Long spuCategoryId;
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
    private StoreGoodsInfo goodsInfo;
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

    /**
     * 营销视频ID
     */
    private Long videoId;
}
