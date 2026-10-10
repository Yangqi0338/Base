package com.newzkl.platform.base.biz.content.model.material;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 素材分页查询条件
 *
 * <p>图片库与视频库各查一次, 媒体类型必填</p>
 *
 * @author Reach
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialQuery extends PageQuery {

    /**
     * 媒体类型
     */
    @NotNull
    private MaterialMediaType mediaType;

    /**
     * 校验分页边界
     *
     * <p>必须分页且每页不超过 100 条</p>
     *
     * @return 是否满足分页边界
     */
    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }
}