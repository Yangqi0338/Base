package com.newzkl.platform.base.biz.sys.model.folder.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 文件夹条目数量增减事件
 *
 * <p>由业务域发出, biz-sys 消费后按 delta 原子加减; 一次业务动作合并为一条消息</p>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FolderCountEvent implements Serializable {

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
