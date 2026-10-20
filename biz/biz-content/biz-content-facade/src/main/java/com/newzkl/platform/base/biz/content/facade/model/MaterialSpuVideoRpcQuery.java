package com.newzkl.platform.base.biz.content.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * SPU 短视频查询入参
 *
 * @author KC
 */
@Data
public class MaterialSpuVideoRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** SPU 主键 */
    @NotNull(message = "SPU 主键不能为空")
    private Long spuId;
}
