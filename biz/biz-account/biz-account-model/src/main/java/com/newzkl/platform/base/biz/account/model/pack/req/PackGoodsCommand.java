package com.newzkl.platform.base.biz.account.model.pack.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;

/**
 * 入会礼包商品写入入参
 *
 * @author KC
 */
@Data
public class PackGoodsCommand implements Serializable {

    /**
     * 礼包商品 ID（新增为空）
     */
    private Long id;

    /**
     * 类型（角色 ID）
     */
    private Integer type;

    /**
     * 礼包等级
     */
    private Integer level;

    /**
     * 礼包金额（分）
     */
    private Integer amount;

    /**
     * 礼包名称
     */
    private String name;

    /**
     * 礼包图片
     */
    @NotEmpty
    private String img;

    /**
     * 礼包简介
     */
    private String desc;

    /**
     * 状态: 下架/上架, 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo state;
}
