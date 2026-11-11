package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

/**
 * 经营助手用户意图
 *
 * <p>对话入口按问题类型分流：数据查询走既有查询管线，行业分析走报告管线</p>
 */
public enum BiIntent {

    /** 经营数据查询 */
    DATA_QUERY,

    /** 行业分析报告 */
    INDUSTRY_REPORT;
}
