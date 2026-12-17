package com.newzkl.platform.base.common.core.redis;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.enums.ModuleEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Redis key 枚举
 *
 * <p>语义非持久化值, 故不实现 IEnum。</p>
 */
public class RedisEnum {

    /**
     * key
     */
    @Getter
    @AllArgsConstructor
    public enum Key {
        /* ============ 用户 ============ */
        /**
         * 应用订单, s = 应用订单ID
         */
        APP_ORDER(ModuleEnum.USER, "app_order:%s", "应用订单, s = 应用订单ID"),
        /** 入会礼包预单缓存, s = 礼包订单ID */
        PACK_ORDER_PRE_CACHE(ModuleEnum.USER, "packOrderPre:%s", "入会礼包预单缓存, s = 礼包订单ID"),
        /** 预支付订单缓存, s1 = 门店ID, s2 = 账号ID */
        PRE_PAY_ORDER(ModuleEnum.COMMON, "prePayOrder:%s-%s", "预支付订单缓存, s1 = 门店ID, s2 = 账号ID"),
        /** 微信小程序 access_token(stable_token, 无 %s 裸 key) */
        WX_MA_ACCESS_TOKEN(ModuleEnum.USER, "wx:ma:access_token", "微信小程序 access_token"),
        /** biz-auth 微信小程序 access_token(HuiFuProperties.wxAppId, 无 %s 裸 key) */
        WX_AUTH_ACCESS_TOKEN(ModuleEnum.USER, "wx:auth:access_token", "biz-auth 微信小程序 access_token"),
        /** 父id列表, s = 账号ID */
        PID_LIST(ModuleEnum.USER, "AMC:pidList:%s", "父id列表, s = 账号ID"),
        /** 父角色列表, s = 账号ID */
        PROLE_LIST(ModuleEnum.USER, "AMC:pRoleList:%s", "父角色列表, s = 账号ID"),
        /** 子结构列表, s = 账号ID */
        SUB_STRUCTURE(ModuleEnum.USER, "AMC:subStructure:%s", "子结构列表, s = 账号ID"),
        /**
         * 角色申请资料, s1 = 账号ID, s2 = 角色ID
         */
        ROLE_APPLY_COMMAND(ModuleEnum.COMMON, "role:roleApplyCommand:%s:%s", "角色申请资料, s1 = 账号ID, s2 = 角色ID"),

        /** 项目意向集合，s = 账号 ID */
        INTEREST_PROJECT(null, "project:interest:%s", "项目意向集合，s = 账号 ID"),
        /** 项目意向人数，s = 项目 ID */
        PROJECT_INTEREST_NUM(null, "project:interestNum:%s", "项目意向人数，s = 项目 ID"),

        /** 用户关联门店 ID 列表，s = 账号 ID */
        STORE_ACCOUNT_RELATION(ModuleEnum.COMMON, "store:account:relation:%s", "用户关联门店 ID 列表"),
        /** 营销数据源登录态 */
        MARKETING_AUTH_TOKEN(ModuleEnum.COMMON, "content:marketing:auth:token", "营销数据源登录态"),
        /** 营销节点类型关注集合，s = 账号 ID */
        MARKETING_FESTIVAL_TYPES(ModuleEnum.COMMON, "content:marketing:festivalTypes:%s", "营销节点类型关注集合"),

        /* ============ 商品 ============ */
        /** 商品信息, s = SKU ID */
        SKU(ModuleEnum.GOODS, "sku:%s", "商品信息, s = SKU ID"),
        /** 渠道商商品关系, s = 渠道商ID */
        CHANNEL_RELATION(ModuleEnum.GOODS, "relation:%s", "渠道商商品关系, s = 渠道商ID"),
        /** 样式选品事务锁, s = 渠道商ID */
        STYLE_GOODS_SELECTION_LOCK(ModuleEnum.COMMON, "style:selection:lock:%s", "样式选品事务锁, s = 渠道商ID"),
        /** 三方商品销售范围检查结果 */
        OUT_SKU_CHECK(ModuleEnum.GOODS, "out_sku:check:%s", "三方商品销售范围检查结果"),
        /** 运费模板, s = 运费模板ID */
        FREIGHT_TEMPLATE(ModuleEnum.GOODS, "freight_template:%s", "运费模板, s = 运费模板ID"),
        /** 渠道商服务费, s = 渠道商ID */
        FEE_CONFIG(ModuleEnum.GOODS, "order:fee:%s", "渠道商服务费, s = 渠道商ID"),
        /** 渠道商分润配置, s = 渠道商ID */
        SHARE_CONFIG(ModuleEnum.GOODS, "order:share:%s", "渠道商分润配置, s = 渠道商ID"),
        /** 供应商结算节点, s = 供应商ID */
        SETTLE_ORDER_TYPE(ModuleEnum.GOODS, "order:settle_type:%s", "供应商结算节点, s = 供应商ID"),
        /** 支付状态, s1 = 订单类型, s2 = 订单ID */
        PAYMENT_STATE(ModuleEnum.COMMON, "payment:state:%s:%s", "支付状态, s1 = 订单类型, s2 = 订单ID"),

        /* ============ 财务 ============ */
        /** 供应商结算数据 */
        SUPPLIER_SETTLE_DATA_CACHE(ModuleEnum.FINANCE, "SUPPLIER_SETTLE_DATA_CACHE", "供应商结算数据"),
        /** 运营商杠杆等级 */
        /** 等待分润金额, s = 账号id */
        WAIT_EARNING_AMOUNT(ModuleEnum.FINANCE, "waitEarningAmount:%s", "等待分润金额, s = 账号id"),
        /** 总分润金额 */
        TOTAL_EARNING_AMOUNT(ModuleEnum.FINANCE, "totalEarningAmount", "总分润金额"),

        /* ============ 订单 ============ */
        /** 订单支付锁, s = 订单编号 */
        ORDER_PAY_LOCK_PRE(ModuleEnum.FINANCE, "orderPayLock:%s", "订单支付锁, s = 订单编号"),
        /** 订单支付信息缓存, s = 订单编号 */
        ORDER_PAY_CACHE_PRE(ModuleEnum.FINANCE, "orderPayCache:%s", "订单支付信息缓存, s = 订单编号"),

        /* ============ 物流 ============ */
        /** 快递100 轨迹缓存, s1 = 快递公司编码, s2 = 快递单号 */
        KUAIDI100_TRACK(ModuleEnum.COMMON, "kuaidi100:track:%s:%s", "快递100 轨迹缓存, s1 = 快递公司编码, s2 = 快递单号"),
        /** 快递100 单号识别结果缓存, s = 快递单号 */
        KUAIDI100_COMPANY(ModuleEnum.COMMON, "kuaidi100:company:%s", "快递100 单号识别结果缓存, s = 快递单号"),

        /* ============ 系统 ============ */
        /** 短信分钟发送限制 */
        SMS_SEND_COUNT_MINUTE(ModuleEnum.COMMON, "sms_limit:minute", "短信分钟发送限制"),
        /** 短信小时发送限制 */
        SMS_SEND_COUNT_HOUR(ModuleEnum.COMMON, "sms_limit:hour", "短信小时发送限制"),
        /** 短信 IP 分钟发送限制, s = 客户端 IP */
        SMS_SEND_COUNT_IP_MINUTE(ModuleEnum.COMMON, "sms_limit:ip:minute:%s", "短信 IP 分钟发送限制, s = 客户端 IP"),
        /** 短信 IP 小时发送限制, s = 客户端 IP */
        SMS_SEND_COUNT_IP_HOUR(ModuleEnum.COMMON, "sms_limit:ip:hour:%s", "短信 IP 小时发送限制, s = 客户端 IP"),
        /** SMS (legacy Hash 存储, 已由 SMS_CODE 取代, 保留仅为兼容旧数据) */
        SMS(ModuleEnum.COMMON, "SMS:%s", "SMS"),
        /** 短信验证码(String + TTL), s1 = 短信类型, s2 = 手机号 */
        SMS_CODE(ModuleEnum.COMMON, "SMS_CODE:%s:%s", "短信验证码(String + TTL), s1 = 短信类型, s2 = 手机号"),
        /** 账号权限 code 列表缓存, s1 = client, s2 = 账号ID */
        ACCOUNT_PERM(ModuleEnum.COMMON, "perm:account:%s:%s", "账号权限 code 列表缓存, s1 = client, s2 = 账号ID"),
        /** 账号角色 code 列表缓存, s1 = client, s2 = 账号ID */
        ACCOUNT_ROLE(ModuleEnum.COMMON, "role:account:%s:%s", "账号角色 code 列表缓存, s1 = client, s2 = 账号ID"),

        /* ============ 互动统计 ============ */
        /** 互动统计缓存, s1 = 目标类型, s2 = 目标ID (格式 store:stat:type:ID) */
        STORE_STAT(ModuleEnum.COMMON, "store:stat:%s:%s", "互动统计缓存, s1 = 目标类型, s2 = 目标ID"),
        /** 互动统计同步KEY集合 (Set) */
        STORE_STAT_SYNC_SET(ModuleEnum.COMMON, "store:stat:sync:keys", "互动统计同步KEY集合"),
        /** 互动统计锁, s1 = 目标类型, s2 = 目标ID (格式 store:stat:lock:type:ID) */
        STORE_STAT_LOCK(ModuleEnum.COMMON, "store:stat:lock:%s:%s", "互动统计锁, s1 = 目标类型, s2 = 目标ID"),
        /** 互动统计增量更新锁, s = 统计缓存key */
        STORE_STAT_INCR_LOCK(ModuleEnum.COMMON, "lock:finalValue:%s", "互动统计增量更新锁, s = 统计缓存key"),
        /** 互动统计定时同步任务锁 */
        STORE_STAT_SYNC_TASK_LOCK(ModuleEnum.COMMON, "store:stat:sync:task:lock", "互动统计定时同步任务锁"),

        /* ============ 课程 ============ */
        /** 章节观看事件缓冲队列 (RDeque, 待落库观看事件 JSON) */
        COURSE_CHAPTER_WATCH_BUCKET(ModuleEnum.COMMON, "course:chapter:watch:bucket", "章节观看事件缓冲队列"),
        /** 章节观看同步任务锁 (防多实例重复执行) */
        COURSE_CHAPTER_WATCH_SYNC_TASK_LOCK(ModuleEnum.COMMON, "course:chapter:watch:sync:task:lock", "章节观看同步任务锁"),
        /** 章节观看记录缓存, s1 = 用户ID, s2 = 章节ID (Hash: watchDuration/playPosition/totalWatchTimes) */
        COURSE_CHAPTER_WATCH_RECORD(ModuleEnum.COMMON, "course:watch:record:%s:%s", "章节观看记录缓存, s1 = 用户ID, s2 = 章节ID"),
        /** 课程购买防并发锁, s1 = 用户ID, s2 = 课程ID */
        COURSE_PURCHASE_LOCK(ModuleEnum.COMMON, "course:purchase:lock:%s:%s", "课程购买防并发锁, s1 = 用户ID, s2 = 课程ID"),

        /* ============ BI 事件缓冲 ============ */
        /** BI 事件缓冲队列, s = eventType 枚举名 (List, JSON 事件) */
        BI_EVENT_BUFFER(ModuleEnum.COMMON, "bi:event:buffer:%s", "BI 事件缓冲队列, s = eventType"),

        /* ============ 找回密码 ============ */
        /** 找回密码 nonce 分布式锁, s = nonce */
        RESET_PWD_NONCE_LOCK(ModuleEnum.COMMON, "reset:pwd:nonce:lock:%s", "找回密码 nonce 分布式锁, s = nonce"),
        /** 找回密码「设备+手机号」验证通过标记, s1 = 手机号, s2 = 设备码 */
        RESET_PWD_DEVICE(ModuleEnum.COMMON, "reset:pwd:device:%s:%s", "找回密码设备验证通过标记, s1 = 手机号, s2 = 设备码"),
        /** 找回密码 nonce 防重放标记, s = nonce */
        RESET_PWD_NONCE(ModuleEnum.COMMON, "reset:pwd:nonce:%s", "找回密码 nonce 防重放标记, s = nonce"),
        /** 找回密码接口限流, s = 限流标识 */
        RESET_PWD_RATE_LIMIT(ModuleEnum.COMMON, "reset:pwd:rate:%s", "找回密码接口限流, s = 限流标识"),

        /* ============ 黄金价格 ============ */
        /** 黄金实时价格缓存 */
        GOLD_REAL_TIME_PRICE(ModuleEnum.COMMON, "GoldRealTimePrice::realTimePrice", "黄金实时价格缓存"),
        /** 黄金价格更新时间缓存 */
        GOLD_UPDATE_TIME(ModuleEnum.COMMON, "GoldRealTimePrice::updateTime", "黄金价格更新时间缓存"),

        /* ============ 活动 ============ */
        /** 活动其它配置缓存, s = 配置ID */
        ACTIVITY_OTHER_CONFIG(ModuleEnum.COMMON, "otherConfig:%s", "活动其它配置缓存, s = 配置ID"),

        /** 短信验证码存储 Hash 大 key (field = 手机号) */
        SMS_CODE_HASH(ModuleEnum.COMMON, "SMS:", "短信验证码存储 Hash 大 key"),

        /* ============ BI 统计缓存 ============ */
        /** 平台/管理员后台首页概览缓存 */
        BI_ADMIN_OVERVIEW(ModuleEnum.COMMON, "bi:admin:overview", "平台/管理员后台首页概览缓存"),
        /** 平台近7日交易趋势缓存 */
        BI_ADMIN_TREND(ModuleEnum.COMMON, "bi:admin:overview:trend", "平台近7日交易趋势缓存"),
        /** 平台本月累计缓存 */
        BI_ADMIN_MONTH_SUMMARY(ModuleEnum.COMMON, "bi:admin:overview:month", "平台本月累计缓存"),
        /** AI 智能中心概览缓存 */
        BI_ADMIN_AI_OVERVIEW(ModuleEnum.COMMON, "bi:admin:ai:overview", "AI 智能中心概览缓存"),
        /** AI 智能中心今日调用次数缓存 */
        BI_ADMIN_AI_TODAY_CALL_COUNT(ModuleEnum.COMMON, "bi:admin:ai:today:call-count", "AI 智能中心今日调用次数缓存"),
        /** 学习中心今日访问概况缓存 */
        BI_ADMIN_LEARNING_OVERVIEW(ModuleEnum.COMMON, "bi:admin:learning:overview", "学习中心今日访问概况缓存"),
        /** 学习内容访问趋势缓存(s1=起始日, s2=结束日) */
        BI_ADMIN_LEARNING_TREND(ModuleEnum.COMMON, "bi:admin:learning:trend:%s:%s", "学习内容访问趋势缓存(按区间)"),
        /** 供应商首页概览缓存(%s=账号ID) */
        BI_SUPPLIER_OVERVIEW(ModuleEnum.COMMON, "bi:supplier:overview:%s", "供应商首页概览缓存(按账号)"),
        /** 供应商待办总览缓存(%s=账号ID) */
        BI_SUPPLIER_TODO(ModuleEnum.COMMON, "bi:supplier:todo:%s", "供应商待办总览缓存(按账号)"),
        /** 供应商供货结算趋势缓存(%s=账号ID; 区间固定近 12 个自然月) */
        BI_SUPPLIER_SETTLE_TREND(ModuleEnum.COMMON, "bi:supplier:settle:trend:%s", "供应商供货结算趋势缓存(按账号, 区间固定)"),
        /** 供应商商品销售排行缓存(%s=%s账号ID:%s排序) */
        BI_SUPPLIER_GOODS_RANK(ModuleEnum.COMMON, "bi:supplier:goods:rank:%s:%s", "供应商商品销售排行缓存(账号+排序)"),
        /** 渠道商首页概览缓存(%s=账号ID) */
        BI_CHANNEL_HOME(ModuleEnum.COMMON, "bi:channel:overview:home:%s", "渠道商首页概览缓存(按账号)"),
        /** 渠道商本周交易走势缓存(%s=账号ID) */
        BI_CHANNEL_WEEK(ModuleEnum.COMMON, "bi:channel:overview:week:%s", "渠道商本周交易走势缓存(按账号)"),
        /** 渠道商本月交易走势缓存(%s=账号ID) */
        BI_CHANNEL_MONTH(ModuleEnum.COMMON, "bi:channel:overview:month:%s", "渠道商本月交易走势缓存(按账号)"),
        /** 服务商首页概览缓存 */
        BI_PARTNER_OVERVIEW(ModuleEnum.COMMON, "bi:partner:overview", "服务商首页概览缓存"),
        /** 门店经营总览缓存(%s=账号ID, %s=门店ID) */
        BI_STORE_OVERVIEW(ModuleEnum.COMMON, "bi:store:overview:%s:%s", "门店经营总览缓存(账号+门店)"),
        /** 门店近30天趋势缓存(%s=账号ID, %s=门店ID) */
        BI_STORE_TREND(ModuleEnum.COMMON, "bi:store:trend:%s:%s", "门店近30天趋势缓存(账号+门店)"),
        /** 门店消费结构缓存(%s=账号ID, %s=门店ID) */
        /** 门店经营数据流缓存(%s=账号ID, %s=门店ID) */
        BI_STORE_DATAFLOW(ModuleEnum.COMMON, "bi:store:dataflow:%s:%s", "门店经营数据流缓存(账号+门店)"),
        /** 平台可信存证网络总览缓存(平台级, 不按主体) */
        BI_PLATFORM_EVIDENCE(ModuleEnum.COMMON, "bi:platform:evidence", "平台可信存证网络总览缓存"),
        /** 平台数字底座首页(数据汇聚中心)缓存(平台级, 不按主体) */
        BI_PLATFORM_HOME_PAGE(ModuleEnum.COMMON, "bi:platform:home-page", "平台数字底座首页缓存"),

        /* ============ 兑换码 ============ */
        /** 兑换码核销失败次数, s = 账号ID */
        REDEMPTION_CODE_REDEEM_FAIL(ModuleEnum.COMMON, "market:redeemCode:fail:%s", "兑换码核销失败次数, s = 账号ID"),

        EMPTY(ModuleEnum.COMMON, "", ""),
        UN_PERMISSION_KEY_PREFIX(ModuleEnum.COMMON, "gateway:un_permission:", ""),
        INTERFACE_KEY_PREFIX(ModuleEnum.COMMON, "interface:list:", ""),

        ;

        private final ModuleEnum module;
        private final String code;
        private final String value;

        public String getCode(Object... params) {
            return String.format(this.getCode(), params);
        }

        public String getCode() {
            if (module == null || StrUtil.isBlank(module.getCode())) {
                return code;
            }
            return module.getCode() + ":" + code;
        }

        @Override
        public String toString() {
            return getCode();
        }
    }
}
