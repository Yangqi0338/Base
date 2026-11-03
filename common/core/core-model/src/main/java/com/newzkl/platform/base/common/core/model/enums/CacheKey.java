package com.newzkl.platform.base.common.core.model.enums;

/**
 * 缓存 key 常量集
 *
 * <p>各 biz 域原按域复制同名常量接口, 现合并至 core-model 单一副本 (account 版为全集, 无键名/值冲突)</p>
 */
public interface CacheKey {

    String AMC_PID_LIST = "AMC:pidList:%s";
    String AMC_PROLE_LIST = "AMC:pRoleList:%s";
    String AMC_SUB_STRUCTURE = "AMC:subStructure:%s";

    String PAYMENT_STATE = "payment:state:{}:{}";

    String INTEREST_PROJECT = "project:interest:{}";
    String PROJECT_INTEREST_NUM = "project:interestNum:{}";

    /**
     * 用户关联门店ID列表，参数: accountId
     */
    String STORE_ACCOUNT_RELATION = "store:account:relation:{}";

    /**
     * 蝉妈妈登录态
     */
    String CHANMAMA_AUTH_TOKEN = "content:chanmama:auth:token";

    /**
     * 蝉妈妈营销日历缓存
     * @ext 参数依次为 startTime、endTime
     */
    String CHANMAMA_CALENDAR = "content:chanmama:calendar:{}:{}";

    /**
     * 蝉妈妈单日热点详情缓存
     * @ext 参数依次为 day、festivalType、title
     */
    String CHANMAMA_DAY_DETAIL = "content:chanmama:dayDetail:{}:{}:{}";

    /**
     * 蝉妈妈单日营销热度趋势缓存
     * @ext 参数依次为 day、festivalType、title
     */
    String CHANMAMA_DAY_TREND = "content:chanmama:dayTrend:{}:{}:{}";

}
