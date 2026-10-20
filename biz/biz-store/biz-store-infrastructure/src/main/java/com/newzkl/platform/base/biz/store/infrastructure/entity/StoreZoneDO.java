package com.newzkl.platform.base.biz.store.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreZoneEnum;
import lombok.Data;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 门店专区领域对象
 *
 * <p>单表两型：{@code dataType=LOCAL} 为专区头，{@code dataType=GOODS} 为专区商品快照行，
 * 快照行通过 {@code pid} 关联专区头主键。</p>
 *
 * @author KC
 */
@Data
@TableName(autoResultMap = true)
public class StoreZoneDO extends BaseDO {

    /**
     * 专区code（仅专区头行有值）
     */
    @Index
    private String zoneCode;

    /**
     * 专区名称
     */
    private String zoneName;

    /**
     * 专区副标题
     */
    private String zoneSubtitle;

    /**
     * 描述
     */
    private String zoneDescribe;

    /**
     * 状态: 启用 / 禁用, 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo state;

    /**
     * 商品个数
     */
    private Integer goodsNum;

    /**
     * 订单个数
     */
    private Integer orderNum;

    /**
     * 背景图（逗号拼接）
     */
    @ColumnType(length = 2000)
    private String backgroundImages;

    /**
     * 数据类型：0 专区本地数据,1 商品快照
     */
    @Index
    private StoreZoneEnum.Type dataType;

    /**
     * 上级专区id（专区行为 0，商品快照行为专区头 id）
     */
    @Index
    private Long pid;

    /**
     * 商品id（商品快照行）
     */
    @Index
    private Long goodsId;

    /**
     * 门店id（商品快照行）
     */
    @Index
    private Long storeId;

    /**
     * 门店名称（商品快照行）
     */
    private String storeName;

    /**
     * 商品信息快照（JSON 列，预留）
     */
    @JsonSerializable
    private StoreGoodsInfo goodsInfo;
}
