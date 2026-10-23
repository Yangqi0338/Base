package com.newzkl.platform.base.biz.content.model.banner.query;

import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * C 端轮播图查询入参
 *
 * @author KC
 */
@Data
public class BannerQuery implements Serializable {

    /**
     * 业务类型
     */
    @NotNull
    private BannerBizType bizType;
}
