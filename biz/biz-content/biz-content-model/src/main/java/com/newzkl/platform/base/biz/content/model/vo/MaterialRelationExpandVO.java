package com.newzkl.platform.base.biz.content.model.vo;

import lombok.Data;

/**
 * 素材关联扩展信息
 *
 * @author KC
 */
@Data
public class MaterialRelationExpandVO {

    /**
     * 关联时的素材展示名
     */
    private String materialName;

    /**
     * 渠道视频展示商品名
     */
    private String videoShowSpuName;
}
