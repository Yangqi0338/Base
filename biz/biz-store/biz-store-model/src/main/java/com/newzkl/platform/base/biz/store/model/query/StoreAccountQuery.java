package com.newzkl.platform.base.biz.store.model.query;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;

import java.util.List;

/**
 * 渠道商分页查询
 */
@Data
public class StoreAccountQuery extends BizPageQuery {

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 门店ID集合 (查询)
     */
    private List<Long> storeIdList;

    /**
     * 是否默认门店
     * @ext YES 时仅取默认门店, 为空时不限
     */
    private CommonEnum.YesOrNo isDefault;

    /**
     * 昵称 (查询)
     */
    private String nickname;

    /**
     * 绑定时间左
     */
    private String bandTimeL;

    /**
     * 绑定时间右
     */
    private String bandTimeR;

    /**
     * 消费金额左
     */
    private Integer payAmountL;

    /**
     * 消费金额右
     */
    private Integer payAmountR;

    /**
     * 进店时间左
     */
    private String viewTimeL;

    /**
     * 进店时间右
     */
    private String viewTimeR;

    /**
     * 拉黑状态, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo relationType;

    public void setStoreId(Long storeId) {
        this.storeIdList = doWrapperList(storeIdList, storeId);
    }
}
