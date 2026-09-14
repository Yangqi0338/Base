package com.newzkl.platform.base.biz.goods.action.cmd;

import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;
import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
         * 全量商品 SPU ID 列表 (顺序即展示顺序)
         */
        @NotEmpty
        @Size(max = 5)
        private List<Long> spuIdList;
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
