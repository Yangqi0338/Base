package com.newzkl.platform.base.biz.goods.action.cmd;

import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;
import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 推荐位入参命令集合
 */
public class RecommendCmd {

    /**
     * 推荐位保存命令
     */
    @Data
    public static class SaveCommand {
        /**
         * 推荐位类型
         */
        @NotNull
        private RecommendEnum.Type type;
        /**
         * 全量商品列表 (channelId + storeId + spuId 即一个商品, 顺序即展示顺序)
         */
        @NotEmpty
        @Valid
        private List<GoodsCommand> goodsList;
    }

    /**
     * 推荐位商品命令 (channelId + storeId + spuId 三元组即一个商品)
     */
    @Data
    public static class GoodsCommand {
        /**
         * 渠道商ID
         */
        @NotNull
        private Long channelId;
        /**
         * 门店ID
         */
        @NotNull
        private Long storeId;
        /**
         * 商品SPU ID
         */
        @NotNull
        private Long spuId;
        /**
         * 商品ID
         */
        private Long goodsId;
    }

    /**
     * 推荐位清空命令
     */
    @Data
    public static class ClearCommand {
        /**
         * 推荐位类型
         */
        @NotNull
        private RecommendEnum.Type type;
    }

    /**
     * 推荐位列表查询命令
     */
    @Data
    public static class ListCommand {
        /**
         * 推荐位类型
         */
        @NotNull
        private RecommendEnum.Type type;
    }
}
