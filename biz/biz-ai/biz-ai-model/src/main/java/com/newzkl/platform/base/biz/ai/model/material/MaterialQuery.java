package com.newzkl.platform.base.biz.ai.model.material;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 素材分页查询条件
 *
 * <p>图片库与视频库各查一次, 媒体类型必填</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialQuery extends PageQuery {

    /**
     * 媒体类型
     */
    @NotNull
    private MaterialMediaType mediaType;

    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }
}
