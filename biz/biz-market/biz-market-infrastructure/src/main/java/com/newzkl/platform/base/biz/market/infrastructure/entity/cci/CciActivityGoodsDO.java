package com.newzkl.platform.base.biz.market.infrastructure.entity.cci;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciGoodsSnapshot;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * CCI 分销活动商品 (选品明细)
 *
 * <p>选品来源 = 渠道商已选品列表; C 端查询活动商品列表只取本表 state 有效行,
 * 活动维度商品 ID 集走 Redis 缓存 (RedisEnum.Key.ACTIVITY_CCI_GOODS)</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class CciActivityGoodsDO extends BaseDO {

    /**
     * 活动ID
     */
    @Index
    private Long activityId;

    /**
     * 渠道商ID
     * @ext 选品来源 = 渠道商已选品列表
     */
    @Index
    private Long channelId;

    /**
     * SPU ID
     */
    @Index
    private Long spuId;

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * 商品快照
     * @ext JSON 列, 选品落库时固化名称/主图/销售价
     */
    @JsonSerializable
    private CciGoodsSnapshot goodsSnapshot;

    /**
     * 商品 CCI 奖励值
     * @ext C 端展示"返 XX CCI"按 commissionUnit 折算, 与活动奖励配置的 cciAmount 独立
     */
    private Money commissionCci;

    /**
     * 商品 CCI 奖励单位
     * @ext FIXED=固定值 (展示原值个数), PERCENT=百分比 (按商品价折算展示个数); 存量数据缺省按 FIXED
     */
    private CciActivityEnum.AwardUnit commissionUnit;

    /**
     * 商品状态
     * @ext YES=有效, NO=移除; 移除行保留作追溯
     */
    @Index
    private CommonEnum.YesOrNo state;

    /**
     * 失效标记
     * @ext NORMAL=1 正常, INVALID=0 失效; 商品在架联动 (下架置失效, 重新上架恢复), 与 state 人工移除解耦; 行可见 = state 有效且本标记正常
     */
    private CciActivityEnum.GoodsFlag validFlag;
}
