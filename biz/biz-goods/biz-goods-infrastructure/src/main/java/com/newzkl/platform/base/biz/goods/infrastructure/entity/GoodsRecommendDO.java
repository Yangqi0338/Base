package com.newzkl.platform.base.biz.goods.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;
import lombok.Data;

/**
 * 商品推荐位数据对象 (DO)
 */
@Data
@TableName(autoResultMap = true)
public class  GoodsRecommendDO extends BaseDO {

    /**
     * 渠道商账号ID
     */
    private Long accountId;

    /**
     * 渠道商ID
     * @ext 商品归属渠道商, 前端传入; 归属与维护人分离, account_id 列 = 维护人
     */
    private Long channelId;

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 推荐位类型
     */
    private RecommendEnum.Type type;

    /**
     * 商品SPU ID
     */
    private Long spuId;

    /**
     * 商品ID
     */
    private Long goodsId;

    /**
     * 排序号(0起, 越小越靠前)
     */
    private Integer sort;
}
