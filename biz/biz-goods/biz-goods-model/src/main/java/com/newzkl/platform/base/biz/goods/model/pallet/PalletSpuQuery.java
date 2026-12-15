package com.newzkl.platform.base.biz.goods.model.pallet;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 货盘商品分页与详情查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PalletSpuQuery extends PageQuery {

    /**
     * 直接供货平台，hdh 或 le_tai，仅单实现时可省略
     */
    private String platformType;

    /**
     * 旧版商品来源，2 表示会订货
     */
    private Integer spuChannelSource;

    /**
     * 外部商品 ID，详情查询时使用
     */
    private String outSpuId;

    /**
     * 乐态原始商品 ID 集合
     */
    private List<Long> spuIdList;

    /**
     * 乐态商品名称关键字
     */
    private String spuName;

    /**
     * 乐态类目 ID
     */
    private Long categoryId;

    /**
     * 商品名称关键字
     */
    private String name;

    /**
     * 一级类目 ID
     */
    private Long cateId1;

    /**
     * 二级类目 ID
     */
    private Long cateId2;

    /**
     * 三级类目 ID
     */
    private Long cateId3;

    /**
     * 渠道类型列表
     */
    private List<Integer> channelTypes;
}
