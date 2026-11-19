package com.newzkl.platform.base.biz.content.model.entity;

import com.newzkl.platform.base.biz.content.model.vo.MaterialRelationExpandVO;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 素材关联持久化数据
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialRelationDTO extends BaseDTO {

    /**
     * 素材主键
     */
    private Long materialId;

    /**
     * 业务主键 (SPU 主键 / 项目主键)
     */
    private Long bizId;

    /**
     * 业务类型
     */
    private MaterialEnum.BizType type;

    /**
     * 关联扩展信息
     */
    private MaterialRelationExpandVO expand;

    /**
     * 顺序, 从 0 开始
     */
    private Integer sort;
}
