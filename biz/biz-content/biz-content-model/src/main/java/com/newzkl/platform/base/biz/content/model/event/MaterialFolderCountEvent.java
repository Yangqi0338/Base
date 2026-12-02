package com.newzkl.platform.base.biz.content.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 素材文件夹条目增减事件
 *
 * <p>投递 {@code folder:count}; 字段与 biz-sys {@code FolderCountEvent} 按 JSON 字段名对齐</p>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialFolderCountEvent implements Serializable {

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 各文件夹增量
     */
    private List<Item> items;

    /**
     * 单个文件夹增量
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item implements Serializable {

        /**
         * 文件夹主键
         */
        private Long folderId;

        /**
         * 增量
         * @ext 正数增加, 负数减少
         */
        private Integer delta;
    }
}
