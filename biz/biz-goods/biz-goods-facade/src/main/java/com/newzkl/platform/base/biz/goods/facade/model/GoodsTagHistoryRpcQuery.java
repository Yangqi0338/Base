package com.newzkl.platform.base.biz.goods.facade.model;

import com.newzkl.platform.base.common.ddd.model.vo.SpuTagsVO;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 历史标签授权查询
 */
@Data
public class GoodsTagHistoryRpcQuery implements Serializable {
    /**
     * 完整历史快照
     */
    private List<SpuTagsVO> snapshots;
    /**
     * 服务端确定的有效身份
     */
    private Long identityCode;
}
