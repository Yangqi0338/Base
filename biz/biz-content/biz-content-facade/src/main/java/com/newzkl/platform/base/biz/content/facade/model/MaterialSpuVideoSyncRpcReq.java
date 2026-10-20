package com.newzkl.platform.base.biz.content.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * SPU 短视频同步入参
 *
 * @author KC
 */
@Data
public class MaterialSpuVideoSyncRpcReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 账号 ID */
    @NotNull(message = "账号 ID 不能为空")
    private Long accountId;

    /** SPU 主键 */
    @NotNull(message = "SPU 主键不能为空")
    private Long spuId;

    /** 短视频素材主键列表; 空列表表示清空 */
    private List<Long> materialIds;
}
