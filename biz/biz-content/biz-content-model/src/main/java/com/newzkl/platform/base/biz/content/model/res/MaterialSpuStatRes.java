package com.newzkl.platform.base.biz.content.model.res;

import lombok.Data;

import java.util.List;

/**
 * 素材关联商品统计
 *
 * @author KC
 */
@Data
public class MaterialSpuStatRes {

    /**
     * 关联素材数最多的前 N 个商品
     * @ext 按素材数降序、商品主键升序
     */
    private List<Item> topList = List.of();

    /**
     * 全部关联商品主键
     * @ext 按素材数降序、商品主键升序, 供「其他」入口查询商品
     */
    private List<Long> spuIdList = List.of();

    /**
     * 单个商品统计
     */
    @Data
    public static class Item {

        /**
         * 商品信息
         * @ext 商品已删除时只有 id
         */
        private SpuSimpleVO spu;

        /**
         * 关联素材数
         */
        private Integer count;
    }
}
