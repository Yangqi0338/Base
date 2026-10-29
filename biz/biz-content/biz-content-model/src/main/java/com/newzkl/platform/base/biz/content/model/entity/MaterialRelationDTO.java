package com.newzkl.platform.base.biz.content.model.entity;

import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 素材关联持久化数据
 *
 * <p>一行表示「业务对象 ↔ 素材」的关联: 商品短视频必带 {@code materialId};
 * 项目视频等外置素材业务可只带 {@code url} 快照</p>
 *
 * @author KC
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaterialRelationDTO {

    /** 主键 */
    private Long id;

    /** 素材主键, 外置素材业务为空 */
    private Long materialId;

    /** 业务主键 (SPU 主键 / 项目主键) */
    private Long bizId;

    /** 业务类型 */
    private MaterialEnum.BizType type;

    /** 业务展示名 (项目视频名称; 商品短视频可空) */
    private String name;

    /** 外部素材地址 (项目视频等外置素材必填; 素材库短视频可空) */
    private String url;

    /** 顺序, 从 0 开始 */
    private Integer sort;

    /** 业务扩展信息 */
    private String extra;

    /** 创建时间 */
    private LocalDateTime createTime;
}
