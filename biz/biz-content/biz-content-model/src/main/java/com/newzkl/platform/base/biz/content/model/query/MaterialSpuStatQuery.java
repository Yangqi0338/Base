package com.newzkl.platform.base.biz.content.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 素材关联商品统计条件
 *
 * @author KC
 */
@Data
public class MaterialSpuStatQuery {

    /**
     * 媒体类型
     * @ext 为空统计全部
     */
    private MaterialEnum.MediaType mediaType;

    /**
     * 文件夹主键
     * @ext 为空统计全部文件夹
     */
    private Long folderId;

    /**
     * 返回前 N 个商品
     * @ext 默认 3
     */
    @Min(1)
    @Max(50)
    private Integer topN;
}
