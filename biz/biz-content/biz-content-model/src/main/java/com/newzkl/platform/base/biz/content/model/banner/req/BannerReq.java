package com.newzkl.platform.base.biz.content.model.banner.req;

import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerJumpType;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 轮播图新增/修改入参
 *
 * @author KC
 */
@Data
public class BannerReq implements Serializable {

    /**
     * 主键ID(新增时为空, 修改必填)
     */
    private Long id;

    /**
     * 业务类型
     */
    @NotNull
    private BannerBizType bizType;

    /**
     * 轮播图地址
     */
    @NotBlank
    @Size(max = 512)
    private String imageUrl;

    /**
     * 跳转类型
     */
    @NotNull
    private BannerJumpType jumpType;

    /**
     * 跳转目标ID
     */
    @NotNull
    @Positive
    private Long jumpId;

    /**
     * 排序值
     * @ext 升序, 值越小越靠前; 为空时取 0
     */
    private Integer sort;

    /**
     * 是否启用
     */
    @NotNull
    private CommonEnum.YesOrNo isEnabled;
}
