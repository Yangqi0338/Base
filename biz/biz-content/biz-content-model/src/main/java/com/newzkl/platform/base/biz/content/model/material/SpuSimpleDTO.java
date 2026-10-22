package com.newzkl.platform.base.biz.content.model.material;

import lombok.Data;

import java.io.Serializable;

/**
 * SPU 简要信息
 *
 * <p>内容域读取 goods 域 SPU 的跨域映射, 用于素材业务校验与列表回填</p>
 *
 * @author KC
 */
@Data
public class SpuSimpleDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** SPU 主键 */
    private Long id;

    /** 账号 ID */
    private Long accountId;

    /** 商品编码 */
    private String code;

    /** 商品名称 */
    private String name;

    /** 商品主图 */
    private String img;
}
