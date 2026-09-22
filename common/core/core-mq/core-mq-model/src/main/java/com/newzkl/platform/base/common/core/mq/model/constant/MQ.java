package com.newzkl.platform.base.common.core.mq.model.constant;

public interface MQ {

    interface Tag {
        /**
         * 商品订单:支付成功
         */
        String GOODS_ORDER_PAY_SUCCESS = "goodsorder:paysuccess";
        String GOODS_ORDER_PAY_SUCCESS_MESSAGE = "goodsorder-paysuccess-message";
        String GOODS_ORDER_PAY_SUCCESS_BI_MESSAGE = "goodsorder-paysuccess-bi-message";
        /**
         * 订单:下单(订单构建; 非已支付订单口径)
         */
        String ORDER_CREATE = "order:create";
        String ORDER_CREATE_BI_MESSAGE = "order-create-bi-message";
        /**
         * 商品售后:售后通过
         */
        String REFUND_PASS = "refund:pass";
        String REFUND_PASS_MESSAGE = "refund-pass-message";
        String REFUND_PASS_BI_MESSAGE = "refund-pass-bi-message";
        /**
         * 售后:发起售后申请(买家/渠道商提交售后单, 逐售后单投递)
         *
         * <p>语义 = 该供应商「进行中售后单」+1; 与 {@code ORDER_REFUND_FINISH} 成对</p>
         */
        String ORDER_REFUND_APPLY = "order:refund:apply";
        String ORDER_REFUND_APPLY_BI_MESSAGE = "order-refund-apply-bi-message";
        /**
         * 售后:售后结束(进入终态: 已完成/已拒绝/已关闭, 逐售后单投递)
         *
         * <p>语义 = 该供应商「进行中售后单」-1; 方向与发起相反, 故单独一个 tag</p>
         */
        String ORDER_REFUND_FINISH = "order:refund:finish";
        String ORDER_REFUND_FINISH_BI_MESSAGE = "order-refund-finish-bi-message";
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
         * 售后单:状态变更
         */
        String REFUND_STATE_EVENT = "refund:state";
        /**
         * 课程章节观看记录
         */
        String COURSE_CHAPTER_WATCH_RECORD_EVENT = "course:chapter:watch:record";
        String COURSE_CHAPTER_WATCH_RECORD_MESSAGE = "course-chapter-watch-record-message";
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
        String BLOCKCHAIN_ON_MESSAGE = "blockchain-on-message";
        String BLOCKCHAIN_ON_BI_MESSAGE = "blockchain-on-bi-message";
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
         * 商品:SPU 提交审核(供应商提交, 进入待审核)
         */
        String GOODS_SPU_AUDIT_SUBMIT = "goods:spu:audit:submit";
        String GOODS_SPU_AUDIT_SUBMIT_BI_MESSAGE = "goods-spu-audit-submit-bi-message";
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
         * 审批:SPU 变更工单提交(商品变更走工单, 逐工单投递)
         *
         * <p>语义 = 该供应商「待审核工单」+1; 与 {@code AUDIT_WORKTABLE_FINISH} 成对</p>
         */
        String AUDIT_WORKTABLE_SUBMIT = "audit:worktable:submit";
        String AUDIT_WORKTABLE_SUBMIT_BI_MESSAGE = "audit-worktable-submit-bi-message";
        /**
         * 审批:SPU 变更工单审核终结(通过/拒绝/停止三终态, 逐工单投递)
         *
         * <p>语义 = 该供应商「待审核工单」-1。三个终态对下游算法一致(均 -1), 故共用一个 tag</p>
         */
        String AUDIT_WORKTABLE_FINISH = "audit:worktable:finish";
        String AUDIT_WORKTABLE_FINISH_BI_MESSAGE = "audit-worktable-finish-bi-message";
        /**
         * BI 消费组: SPU 审核完成(通过/拒绝/终止 三 tag 共用同负载, 增量同为 -1)
         */
        String GOODS_SPU_AUDIT_FINISH_BI_MESSAGE = "goods-spu-audit-finish-bi-message";
        /**
         * AI 消费组: SPU 审核通过 → 向量索引
         */
        String GOODS_SPU_AUDIT_PASS_AI_INDEX_MESSAGE = "goods-spu-audit-pass-ai-index-message";
        /**
         * 铺货:上架可见性变更(上架/下架/取消选品/删除/恢复后触发下游刷新)
         */
        String GOODS_SPU_LISTED_CHANGE = "goods:spu:listed:change";
        /**
         * AI 消费组: 铺货上架可见性变更 → 刷新商品可见开关
         */
        String GOODS_SPU_LISTED_CHANGE_AI_INDEX_MESSAGE = "goods-spu-listed-change-ai-index-message";
        /**
         * AI 消费组: SPU 上下架 → 刷新商品可见开关(复用 GOODS_SPU_STATE_EVENT tag)
         */
        String GOODS_SPU_STATE_AI_INDEX_MESSAGE = "goods-spu-state-ai-index-message";
        /**
         * AI 消费组: SPU 审核拒绝 → 摘除向量索引
         */
        String GOODS_SPU_AUDIT_REFUSE_AI_INDEX_MESSAGE = "goods-spu-audit-refuse-ai-index-message";
        /**
         * AI 消费组: SPU 审核终止 → 摘除向量索引
         */
        String GOODS_SPU_AUDIT_STOP_AI_INDEX_MESSAGE = "goods-spu-audit-stop-ai-index-message";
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
         * 商品:SKU 价格变更
         */
        String GOODS_SKU_PRICE_EVENT = "goods:sku:price";
        /**
         * 订单:供货订单支付成功(订单全部支付成功, 按"订单 × 供应商"逐条投递)
         */
        String ORDER_SUPPLY_PAID = "order:supply:paid";
        String ORDER_SUPPLY_PAID_BI_MESSAGE = "order-supply-paid-bi-message";
        /**
         * 订单:供货发货完成(该订单该供应商已无待发货 SKU 行, 逐供应商投递)
         *
         * <p>与 {@code ORDER_SUPPLY_PAID} 成对: 支付 +1 / 发货清零 -1, 粒度同为"订单 × 供应商"</p>
         */
        String ORDER_SUPPLY_DELIVERED = "order:supply:delivered";
        String ORDER_SUPPLY_DELIVERED_BI_MESSAGE = "order-supply-delivered-bi-message";
        /**
         * 订单:供货商品售出(订单全部支付成功, 按"供应商 × SPU"逐条投递)
         *
         * <p>语义 = 该供应商该商品的销量/销售额 +; 与 {@code ORDER_SUPPLY_SOLD_REFUND} 成对。
         * 一条消息 = 一个供应商的一个 SPU(同一 SPU 多 SKU 行在投递前已按 SPU 聚合)</p>
         */
        String ORDER_SUPPLY_SOLD = "order:supply:sold";
        String ORDER_SUPPLY_SOLD_BI_MESSAGE = "order-supply-sold-bi-message";
        /**
         * 订单:供货商品退款(退款通过, 按"供应商 × SPU"逐条投递)
         *
         * <p>语义 = 该供应商该商品的销量/销售额 -; 方向与售出相反, 故单独一个 tag</p>
         */
        String ORDER_SUPPLY_SOLD_REFUND = "order:supply:sold-refund";
        String ORDER_SUPPLY_SOLD_REFUND_BI_MESSAGE = "order-supply-sold-refund-bi-message";
        /**
         * 订单:结算完成(生成结算单, 逐供应商投递, 金额单位为分)
         */
        String ORDER_SETTLE_DONE = "order:settle:done";
        String ORDER_SETTLE_DONE_BI_MESSAGE = "order-settle-done-bi-message";
    }
}