package com.newzkl.platform.base.biz.content.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 素材展示信息编辑事件
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MaterialEditEvent implements Serializable {

    /**
     * 素材主键
     */
    private Long materialId;
}
