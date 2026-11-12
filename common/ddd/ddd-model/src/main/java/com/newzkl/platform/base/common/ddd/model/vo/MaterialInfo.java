package com.newzkl.platform.base.common.ddd.model.vo;

import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import lombok.Data;

/**
 * 素材引用信息
 *
 * <p>可指定已有素材 ID，或提交新上传媒体的地址</p>
 *
 * @author KC
 */
@Data
public class MaterialInfo extends BaseInfo {

    /**
     * 地址
     */
    private String url;
}
