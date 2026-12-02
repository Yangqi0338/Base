package com.newzkl.platform.base.biz.sys.model.folder.req;

import com.newzkl.platform.base.common.ddd.model.enums.sys.FolderEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 文件夹新增/编辑请求
 *
 * <p>id 为空新增, 非空编辑; 默认文件夹不可编辑</p>
 *
 * @author KC
 */
@Data
public class FolderSaveReq {

    /**
     * 文件夹主键
     * @ext 为空新增
     */
    private Long id;

    /**
     * 文件夹业务类型
     */
    @NotNull
    private FolderEnum.Type type;

    /**
     * 文件夹名称
     */
    @NotBlank
    @Size(max = 32)
    private String name;

    /**
     * 图标地址
     */
    @Size(max = 512)
    private String icon;

    /**
     * 排序
     * @ext 升序, 为空记 0
     */
    private Integer sort;
}
