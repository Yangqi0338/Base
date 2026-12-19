package com.newzkl.platform.base.common.core.mq.model.constant;

public interface MQ {

    interface Tag {
        /**
         * 商品订单:支付成功
         */
        String GOODS_ORDER_PAY_SUCCESS = "goodsorder:paysuccess";
        String GOODS_ORDER_PAY_SUCCESS_MESSAGE = "goodsorder-paysuccess-message";
        String GOODS_ORDER_PAY_SUCCESS_BI_MESSAGE = "goodsorder-paysuccess-bi-message";
        /** 商品域: 支付成功累计 SPU 销量 */
        String GOODS_SELL_NUM_MESSAGE = "goods-sell-num-message";
        /** 铺货域: 支付成功累计店铺行销量 */
        String MARKET_CATALOG_CHANGED = "market:catalog:changed";
        String STORE_GOODS_MARKET_ACTIVITY = "store:goods:market-activity";
        String STORE_GOODS_MARKET_ACTIVITY_BI_MESSAGE = "store-goods-market-activity-bi-message";

        /**
         * 门店创建成功(数字底座门店主体统计, 事件负载: storeId + occurredAt)
         */
        String STORE_ENTER = "store:enter";
        String STORE_ENTER_BI_MESSAGE = "store-enter-bi-message";
        String STORE_GOODS_SELL_NUM_MESSAGE = "store-goods-sell-num-message";
        /** 市场域: 支付成功累计市场总销量 */
        String MARKET_SELL_NUM_MESSAGE = "market-sell-num-message";
        /** 市场域: 支付成功 CCI 分佣发放消费组 */
        String CCI_COMMISSION_MESSAGE = "cci-commission-message";
        /** 应用市场: 支付成功应用订单落库与权益发放消费组 */
        String APPMARKET_RIGHTS_MESSAGE = "appmarket-rights-message";
        /** 应用市场: 订单状态节点分佣结算消费组 */
        String APPMARKET_REWARD_STATE_MESSAGE = "appmarket-reward-state-message";
        /** 应用市场: 结算完成节点分佣结算消费组 */
        String APPMARKET_REWARD_SETTLE_MESSAGE = "appmarket-reward-settle-message";
        /** 市场域: 订单收货/交易完成节点 CCI 分佣发放消费组 */
        String CCI_COMMISSION_STATE_MESSAGE = "cci-commission-state-message";
        /** 市场域: 订单结算完成节点 CCI 分佣发放消费组 */
        String CCI_COMMISSION_SETTLE_MESSAGE = "cci-commission-settle-message";
        /** 市场域: SPU 上下架联动 CCI 活动商品失效标记消费组 (复用 GOODS_SPU_STATE_EVENT tag) */
        String CCI_ACTIVITY_GOODS_STATE_MESSAGE = "cci-activity-goods-state-message";
        /**
         * 订单:下单(订单构建; 非已支付订单口径)
         */
        String ORDER_CREATE = "order:create";
        String ORDER_CREATE_BI_MESSAGE = "order-create-bi-message";
        /**
         * 门店:新开门店
         */
        String STORE_OPENED = "store:opened";
        String STORE_OPENED_BI_MESSAGE = "store-opened-bi-message";
        /**
         * 商品售后:退款成功(完成打款)
         *
         * <p>供应商工作台按供应商/订单/明细写交易与商品销售退款增量，替代存量售后通过事件</p>
         */
        String ORDER_REFUND_SUCCESS = "order:refund:success";
        String ORDER_REFUND_SUCCESS_BI_MESSAGE = "order-refund-success-bi-message";
        /**
         * 财务:分润消息
         */
        String FINANCE_EARNINGS_EXEC = "finance:earningsexec";
        String FINANCE_EARNINGS_EXEC_MESSAGE = "payment-earnings-message";
        /**
         * 财务:渠道商结算分润收益(结算后渠道商 GOODS_INCOME 分润入账)
         */
        String FINANCE_CHANNEL_INCOME = "finance:channel:income";
        String FINANCE_CHANNEL_INCOME_BI_MESSAGE = "finance-channel-income-bi-message";
        /**
         * 开放平台消费组 订阅商品/订单业务事件后自行反查收件人并推送开发者
         *
         * <p>只是消费组名不是 tag 与 *_BI_MESSAGE 同类: 订阅方组名集中登记便于一处排重。
         * 一类负载一个组: 负载类由 consumer 类的泛型实参决定 且同名组重复订阅会启动失败</p>
         */
        String OPENAPI_GOODS_SPU_STATE_MESSAGE = "openapi-goods-spu-state-message";
        String OPENAPI_GOODS_SPU_EDIT_MESSAGE = "openapi-goods-spu-edit-message";
        String OPENAPI_GOODS_SKU_EDIT_MESSAGE = "openapi-goods-sku-edit-message";
        String OPENAPI_ORDER_STATE_MESSAGE = "openapi-order-state-message";
        String OPENAPI_REFUND_STATE_MESSAGE = "openapi-refund-state-message";
        String OPENAPI_ORDER_DELIVERY_MESSAGE = "openapi-order-delivery-message";
        /**
         * 结算订单
         */
        String SETTLE = "settle";
        String SETTLE_MESSAGE = "settle-message";
        /**
         * 账号权益升级成功
         */
        String LEVEL_UP_SUCCESS = "account:levelUp:success:event";
        String LEVEL_UP_SUCCESS_MESSAGE = "levelUp-success-event-message";
        /**
         * 超时关闭订单
         */
        String TIME_OUT_CLOSE_ORDER_EVENT = "time:out:close:order:msg";
        String TIME_OUT_CLOSE_ORDER_MESSAGE = "time-out-close-order-message";
        /**
         * 订单状态记录:状态变更事件
         */
        String ORDER_STATE_RECORD_EVENT = "order:state:record:msg";
        String ORDER_STATE_RECORD_MESSAGE = "order-state-record-message";
        /**
         * 订单:发货
         */
        String ORDER_DELIVERY_EVENT = "order:delivery";
        /**
         * 订单:交易单状态变更
         */
        String ORDER_STATE_EVENT = "order:state";
        /**
         * 售后单:创建与状态变更
         */
        String REFUND_STATE_EVENT = "refund:state";
        String REFUND_STATE_BI_MESSAGE = "refund-state-bi-message";
        /**
         * 订单:SKU 行状态变更(每行一条, 退款通过等子单状态迁移时投递)
         */
        String ORDER_SKU_STATE_EVENT = "order:sku:state";
        /**
         * 课程章节观看记录
         */
        String COURSE_CHAPTER_WATCH_RECORD_EVENT = "course:chapter:watch:record";
        String COURSE_CHAPTER_WATCH_RECORD_MESSAGE = "course-chapter-watch-record-message";
        /**
         * 学习内容访问(登录用户学习内容详情访问埋点事件, 负载: 内容主键 + 访问人账号 + 访问时间)
         */
        String LEARNING_CONTENT_VISIT_EVENT = "learning:content:visit:event";
        /**
         * 学习内容访问 BI 消费组(同 tag 唯一 BI 消费组)
         */
        String LEARNING_CONTENT_VISIT_EVENT_BI_MESSAGE = "learning-content-visit-event-bi-message";
        /**
         * 退款操作记录
         */
        String REFUND_OPERATION_RECORD_EVENT = "refund:operation:record:msg";
        String REFUND_OPERATION_RECORD_MESSAGE = "refund-operation-record-message";
        /**
         * JobContext clear
         */
        String JOB_CONTEXT_CLEAR = "JOB_CONTEXT_CLEAR";
        /**
         * 账号注册成功(入驻: 会员/供应商/渠道商/服务商/脉脉通渠道商, 事件负载带 identity 区分)
         */
        String ACCOUNT_REGISTERED = "account:registered";
        String ACCOUNT_REGISTERED_MESSAGE = "account-registered-message";
        String ACCOUNT_REGISTERED_BI_MESSAGE = "account-registered-bi-message";
        /**
         * 上链时间
         */
        String BLOCKCHAIN_ON = "blockchain:on";
        String BLOCKCHAIN_ON_BI_MESSAGE = "blockchain-on-bi-message";
        /**
         * 存证核验(控制台核验入口逐次投递, 通过/拦截同 tag, 负载带 result 区分)
         */
        String BLOCKCHAIN_VERIFY = "blockchain:verify";
        String BLOCKCHAIN_VERIFY_BI_MESSAGE = "blockchain-verify-bi-message";
        /**
         * 数据集存证(会员/行为免费存证, 会员注册与档案更新、C 端行为上报同事务投递, 与 BizType.event 同源)
         */
        String MEMBER_DATASET_REGISTER = "member:dataset:register";
        String MEMBER_DATASET_UPDATE = "member:dataset:update";
        String BEHAVIOR_DATASET = "user:behavior:dataset";
        /**
         * 库存变更
         */
        String STOCK_CHANGE = "stock:change";
        String STOCK_CHANGE_MESSAGE = "stock-change-message";
        String STOCK_CHANGE_BI_MESSAGE = "stock-change-bi-message";
        /**
         * 商品状态变动
         */
        String GOODS_STATE = "goods:state";
        String GOODS_STATE_MESSAGE = "goods-state-message";
        String GOODS_STATE_BI_MESSAGE = "goods-state-bi-message";
        /**
         * 商品:SPU 上下架
         */
        String GOODS_SPU_STATE_EVENT = "goods:spu:state";
        /**
         * 商品:SPU 基础信息变更
         */
        String GOODS_SPU_EDIT_EVENT = "goods:spu:edit";
        /**
         * 文件夹:条目数量增减(素材新增/删除/移动)
         */
        String FOLDER_COUNT_EVENT = "folder:count";
        String FOLDER_COUNT_SYS_MESSAGE = "folder-count-sys-message";
        /**
         * 素材:展示信息编辑后同步正常渠道视频
         */
        String MATERIAL_EDIT_EVENT = "material:edit";
        String MATERIAL_EDIT_VIDEO_MESSAGE = "material-edit-video-message";
        /**
         * 业务素材新增
         */
        String MATERIAL_CREATE_EVENT = "material:create";
        String MATERIAL_CREATE_BI_MESSAGE = "material-create-bi-message";
        /**
         * 业务素材关系新增
         */
        String MATERIAL_RELATION_CREATE_EVENT = "material:relation:create";
        String MATERIAL_RELATION_CREATE_BI_MESSAGE = "material-relation-create-bi-message";
        /**
         * 素材保存事件(新增/编辑，含 folderId 触发文件夹计数更新)
         */
        String MATERIAL_SAVE_EVENT = "material:save";
        String MATERIAL_SAVE_SYS_MESSAGE = "material-save-sys-message";
        /**
         * 渠道正常视频引用新增
         */
        String VIDEO_REFERENCE_CREATE_EVENT = "video:reference:create";
        String VIDEO_REFERENCE_CREATE_BI_MESSAGE = "video-reference-create-bi-message";
        /**
         * 商品:SPU 审核通过
         */
        String GOODS_SPU_AUDIT_PASS = "goods:spu:audit:pass";
        /**
         * 商品:SPU 审核拒绝
         */
        String GOODS_SPU_AUDIT_REFUSE = "goods:spu:audit:refuse";
        /**
         * 商品:SPU 审核终止
         */
        String GOODS_SPU_AUDIT_STOP = "goods:spu:audit:stop";
        /**
         * BI 商品审核完成统计消费组
         *
         * <p>通过/拒绝/终止三个 tag 共用负载，仅通过时增加平台商品数</p>
         */
        String GOODS_SPU_AUDIT_FINISH_BI_MESSAGE = "goods-spu-audit-finish-bi-message";
        /**
         * AI 消费组: SPU 上下架 → 维护商品向量索引(在架补点, 非在架摘点, 复用 GOODS_SPU_STATE_EVENT tag)
         */
        String GOODS_SPU_STATE_AI_INDEX_MESSAGE = "goods-spu-state-ai-index-message";
        /**
         * 商品:SKU 变更(仅规格更新, 新增/删除各自独立 tag)
         */
        String GOODS_SKU_EDIT_EVENT = "goods:sku:edit";
        /**
         * 商品:SKU 新增
         */
        String GOODS_SKU_ADD_EVENT = "goods:sku:add";
        String GOODS_SKU_ADD_EVENT_BI_MESSAGE = "goods-sku-add-bi-message";
        /**
         * 商品:SKU 删除
         */
        String GOODS_SKU_DELETE_EVENT = "goods:sku:delete";
        String GOODS_SKU_DELETE_EVENT_BI_MESSAGE = "goods-sku-delete-bi-message";
        /**
         * 商品:门店商品收藏成功(收藏动作成功后投递, 事件负载: 收藏记录 + 归属门店/渠道商 + 收藏时间, 取消收藏不投递)
         */
        String GOODS_COLLECT = "goods:collect";
        String GOODS_COLLECT_BI_MESSAGE = "goods-collect-bi-message";
        /**
         * 商品:SKU 价格变更
         */
        String GOODS_SKU_PRICE_EVENT = "goods:sku:price";
        /** 铺货域价格变更事件消费组(采购价上涨联动下架并刷新快照) */
        String STORE_GOODS_SKU_PRICE_MESSAGE = "store-goods-sku-price-message";
        /**
         * 订单:支付成功(整单一条消息: 订单头 + 全部 SKU 行)
         *
         * <p>语义 = 该单成交的 SKU 销量(件)/货款额/C 端付款额 +, 供应商工作台按供应商/SPU/买家归集。
         * 负载自包含(订单头 + 每行 SKU 原子字段 + 品牌快照), 生产端不按端做筛选或聚合</p>
         */
        String ORDER_PAY_SUCCESS = "order:pay:success";
        String ORDER_PAY_SUCCESS_BI_MESSAGE = "order-pay-success-bi-message";
        /** 门店累计支付订单数与营业额消费组 */
        String STORE_ORDER_PAID_MESSAGE = "store-order-paid-message";
        /**
         * 订单:结算完成(生成结算单, 逐供应商投递, 金额单位为分)
         */
        String ORDER_SETTLE_DONE = "order:settle:done";
        String ORDER_SETTLE_DONE_BI_MESSAGE = "order-settle-done-bi-message";
        /**
         * 订单:全部发货完成(主单进入待收货, 部分发货不投递)
         */
        String ORDER_DELIVERY_DONE = "order:delivery:done";
        String ORDER_DELIVERY_DONE_BI_MESSAGE = "order-delivery-done-bi-message";
        /**
         * 订单:物流签收(定时任务扫物流已签收的发货单投递, 一包裹一条)
         */
        String ORDER_LOGISTICS_SIGNED = "order:logistics:signed";
        /**
         * 订单:物流签收 BI 消费组(同 tag 唯一 BI 消费组, 门店履约节点统计)
         */
        String ORDER_LOGISTICS_SIGNED_BI_MESSAGE = "order-logistics-signed-bi-message";
        /**
         * AI 生成任务:生图/生视频任务创建成功后投递(一次任务一条, 供 BI 统计调用次数)
         */
        String AI_GENERATE_EVENT = "ai:generate";
        String AI_GENERATE_BI_MESSAGE = "ai-generate-bi-message";
        /**
         * AI 任务完成:生图/生视频/标题生成成功后投递(一次任务一条, 供跑马灯动态展示"已生成", 供 BI 统计生成内容数量)
         */
        String AI_TASK_FINISH_EVENT = "ai:task:finish";
        String AI_TASK_FINISH_BI_MESSAGE = "ai-task-finish-bi-message";
        /**
         * 证书中心:证书签发(审核通过投递, 负载含申请单 id)
         *
         * <p>负载 CertificateIssuedEvent: 申请单 id + 证书类型; 上链存证节点 CERTIFICATE_ISSUE
         * 按此 tag 路由, 证书编号由发送侧钩子按存证摘要哈希落 cert_no</p>
         */
        String CERTIFICATE_ISSUED = "certificate:issued";
        /**
         * 商品:渠道商选品(铺货落快照后投递, 负载含铺货行 id + 渠道商账号, 重复铺货不投递)
         */
        String GOODS_DISTRIBUTION_EVENT = "goods:distribution";
        /**
         * 商品:信息修改审核通过(仅 spuUpdate 工单审批通过投递, 负载含工单 id)
         */
        String GOODS_SPU_MODIFY_AUDIT_PASS = "goods:spu:modify:audit:pass";
        String STORE_STYLE_TEMPLATE_CREATE = "store-style-template:create";
        String STORE_STYLE_TEMPLATE_USE = "store-style-template:use";
        String STORE_STYLE_TEMPLATE_CREATE_MESSAGE = "store-style-template-create-message";
        String STORE_STYLE_TEMPLATE_USE_MESSAGE = "store-style-template-use-message";
    }
}
