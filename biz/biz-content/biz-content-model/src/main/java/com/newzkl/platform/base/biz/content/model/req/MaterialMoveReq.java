package com.newzkl.platform.base.biz.content.model.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 素材批量移动请求
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialMoveReq extends MaterialNoListReq {

    /**
     * 目标文件夹
     */
    @NotNull
    private Long folderId;
}
