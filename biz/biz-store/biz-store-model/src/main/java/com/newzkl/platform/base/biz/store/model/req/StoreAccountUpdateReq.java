package com.newzkl.platform.base.biz.store.model.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店客户
 */
@Data
public class StoreAccountUpdateReq implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

    /**
     * 拉黑状态: 已拉黑 / 未拉黑, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo relationType;

}