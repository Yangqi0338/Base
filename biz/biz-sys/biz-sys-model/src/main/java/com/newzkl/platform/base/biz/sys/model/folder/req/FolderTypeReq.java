package com.newzkl.platform.base.biz.sys.model.folder.req;

import com.newzkl.platform.base.common.ddd.model.enums.sys.FolderEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 按文件夹业务类型定位的请求
 *
 * @author KC
 */
@Data
public class FolderTypeReq {

    /**
     * 文件夹业务类型
     */
    @NotNull
    private FolderEnum.Type type;
}
