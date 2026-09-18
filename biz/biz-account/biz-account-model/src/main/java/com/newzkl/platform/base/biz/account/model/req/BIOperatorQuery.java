package com.newzkl.platform.base.biz.account.model.req;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.lang.Opt;

import com.newzkl.platform.base.common.core.model.check.CheckCommand;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.BIEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Data;


import java.util.List;

@Data
public class BIOperatorQuery extends PageQuery {

    /**
     * 维度
     * DATE(0, "当日"),
     * SEVEN_DATE(1, "近7天"),
     * WEEKLY(2, "本周"),
     * MONTHLY(3, "本月"),
     * SEASON(4, "本季度"),
     * YEAR(5, "本年")
     */
    @NotNull(message = "查询维度未指定", groups = {CheckCommand.class})
    private BIEnum.Dimension dimension;

    /** 汇总维度
     TIME(0, "分时"),
     DATE(1, "今日"),
     YESTERDAY(2, "昨日"),
     WEEKLY(3, "本周"),
     MONTHLY(4, "本月"),
     MONTHLY_DATE(5, "上月")
    */
    private List<Integer> summaryDimensionList;

    /* 用户id */
    private Long accountId;

    /* 是否刷新 */
    private Boolean refresh;

    /* 供应商id列表 */
    private List<Long> supplierIdList;

    /* 非对比 */
    private Boolean nonPrevious;

    /*
     * 汇总开始时间
     * */
    private DateTime startDate;

    /*
     * 汇总结束时间
     * */
    private DateTime endDate;

    public Long getAccountId() {
        return Opt.ofNullable(accountId).orElse(SecurityUtils.getAccountId());
    }

}
