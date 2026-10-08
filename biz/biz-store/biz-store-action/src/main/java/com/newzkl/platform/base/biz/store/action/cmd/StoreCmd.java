package com.newzkl.platform.base.biz.store.action.cmd;

import com.newzkl.platform.base.biz.store.model.store.req.StoreReq;
import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 门店入参命令集合
 *
 * @author fang
 */
public class StoreCmd {

    /**
     * 门店 ID 命令
     */
    @Data
    public static class ID {
        /** 门店ID */
        private Long storeId;
    }

    /**
     * 门店编辑命令
     */
    @Data
    public static class Edit {
        /** 主键ID */
        @NotNull(message = "ID不能为空")
        private Long id;
        /** 门店保存请求 */
        private StoreReq storeReq;
    }
}
