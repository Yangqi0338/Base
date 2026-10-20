package com.newzkl.platform.base.biz.store.model.dto;

import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreZoneEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 门店专区领域对象
 *
 * @author KC
 */
@Data
public class StoreZone {

    /**
     * 主键
     */
    private Long id;

    /**
     * 专区code
     */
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
    private String backgroundImages;

    /**
     * 数据类型：0 专区本地数据,1 商品快照
     */
    private StoreZoneEnum.Type dataType;

    /**
     * 上级专区id
     */
    private Long pid;

    /**
     * 商品id（商品快照行）
     */
    private Long goodsId;

    /**
     * 门店id（商品快照行）
     */
    private Long storeId;

    /**
     * 门店名称（商品快照行）
     */
    private String storeName;

    /**
     * 商品信息快照
     */
    private StoreGoodsInfo goodsInfo;

    /**
     * 创建人id
     */
    private Long createId;

    /**
     * 创建人名
     */
    private String createName;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
