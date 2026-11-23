package com.newzkl.platform.base.biz.ai.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * AI 业务枚举
 *
 * <p>按业务维度聚拢 Agent 类型、模型能力与场景、任务状态、生图场景与档位、调用日志状态等枚举，统一入口便于检索与维护</p>
 */
public class AiEnum {

    /**
     * AI Agent 类型枚举
     */
    @Getter
    @AllArgsConstructor
    public enum AgentType implements IEnum<Integer> {

        /** 经营助手（平台/渠道商/供应商三端通用，查数据库生成报表） */
        BI_ASSISTANT(1, "bi", "经营助手",
                "你好，我是经营助手。你可以用自然语言问我经营数据，我会生成报表并解读。"),
        /** 选品助手（渠道商） */
        SELECTION(2, "selection", "选品助手",
                "你好，我是选品助手。告诉我你的目标客群、品类方向或价格带，比如「适合学生党的百元内夏季 T 恤」，我会从商品库检索并给出推荐。"),
        /** 购物导购（会员） */
        SHOPPING_GUIDE(3, "shopping", "购物导购",
                "你好，我是购物导购。说说你想买什么、预算多少、给谁用，我来帮你挑合适的商品。"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        /**
         * URL 路径片段（/ai/chat/{pathPrefix}）
         */
        private final String pathPrefix;
        private final String value;
        /**
         * 静态开场白（不调 AI，省 token，由 /ai/chat/opening 返回）
         */
        private final String opening;

        /**
         * 按 code 取枚举
         *
         * @param code 枚举 code
         * @return 命中枚举，未命中返回 null
         */
        public static AgentType getByCode(Integer code) {
            for (AgentType t : values()) {
                if (t.code.equals(code)) return t;
            }
            return null;
        }

        /**
         * 按路径片段取枚举
         *
         * @param prefix 路径片段
         * @return 命中枚举，未命中返回 null
         */
        public static AgentType getByPrefix(String prefix) {
            for (AgentType t : values()) {
                if (t.pathPrefix.equalsIgnoreCase(prefix)) return t;
            }
            return null;
        }

        /**
         * 按客户端取静态开场白
         *
         * <p>经营助手三端可用且可查数据不同，按端给出对应示例；其余 Agent 与未识别端回落通用开场白</p>
         *
         * @param client 当前客户端
         * @return 该端适用的静态开场白
         */
        public String getOpening(AccountEnum.Client client) {
            if (this != BI_ASSISTANT || client == null) {
                return opening;
            }
            return switch (client) {
                case ADMIN -> "你好，我是经营助手。可以问我平台整体经营情况，比如「今日交易额和昨日对比」「本月新增会员和入驻情况」「近 7 日交易走势」，我会生成报表并解读。";
                case CHANNEL -> "你好，我是经营助手。可以问我店铺的交易与收益，比如「今日收益和昨日对比」「本周销售额走势」「采购金余额还有多少」，我会生成报表并解读。";
                case SUPPLIER -> "你好，我是经营助手。可以问我供货经营情况，比如「本月结算金额」「近 30 天销量最高的商品」「待发货和售后单数量」，我会生成报表并解读。";
                default -> opening;
            };
        }
    }

    /**
     * 经营助手用户意图
     *
     * <p>经营助手对话入口按问题类型分流，不落库、不对外输出</p>
     */
    public enum BiIntent {

        /** 经营数据查询 */
        DATA_QUERY,

        /** 行业分析报告 */
        INDUSTRY_REPORT;
    }

    /**
     * AI 模型能力类型
     */
    @Getter
    @AllArgsConstructor
    public enum ModelType implements IEnum<String> {

        /** 生图 */
        IMAGE("IMAGE","生图"),
        /** 生视频 */
        VIDEO("VIDEO","生视频");

        /**
         * 类型展示名
         */
        @EnumValue
        @JsonValue
        private final String code;
        /**
         * 类型展示名
         */
        private final String value;
    }

    /**
     * 提示词模板分类
     *
     * <p>用于管理端分类维护与 C 端模板分栏展示, 编码稳定不变</p>
     */
    @Getter
    @AllArgsConstructor
    public enum PromptCategory implements IEnum<String> {

        /** 产品演示 */
        PRODUCT_DEMO("PRODUCT_DEMO", "产品演示"),
        /** 信任背书 */
        TRUST_ENDORSEMENT("TRUST_ENDORSEMENT", "信任背书"),
        /** 体验实测 */
        EXPERIENCE_TEST("EXPERIENCE_TEST", "体验实测"),
        /** 剧情演绎 */
        STORY_DRAMA("STORY_DRAMA", "剧情演绎");

        /**
         * 分类编码
         */
        @EnumValue
        @JsonValue
        private final String code;
        /**
         * 分类展示名
         */
        private final String value;

        /**
         * 按编码取分类
         *
         * <p>未命中返回 null, 由入参校验拒绝未知编码</p>
         *
         * @param code 分类编码
         * @return 命中分类, 未命中返回 null
         */
        @JsonCreator
        public static PromptCategory fromCode(String code) {
            return Arrays.stream(values())
                    .filter(category -> category.code.equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 模型运行状态
     */
    @Getter
    @AllArgsConstructor
    public enum ModelStatus implements IEnum<Integer> {

        /** 已停用 */
        DISABLED(0, "已停用"),
        /** 运行中 */
        RUNNING(1, "运行中");

        /**
         * 状态码
         */
        @EnumValue
        @JsonValue
        private final Integer code;

        /**
         * 状态名称
         */
        private final String value;
    }

    /**
     * 模型业务场景编码
     *
     * <p>模型按能力类型挂载场景, 任务发起时按编码取对应场景能力参数</p>
     */
    @Getter
    @AllArgsConstructor
    public enum ModelSceneCode {

        /** 白底图: 商品图文广告图生成, 对外保留白底图入口名 */
        WHITE_BG("白底图", ModelType.IMAGE),
        /** 场景图: 营销广告套图 */
        SCENE("场景图", ModelType.IMAGE),
        /** 商品主图套图: 淘天详情页五张主图 */
        MAIN_IMAGE_SET("商品主图套图", ModelType.IMAGE),
        /** 商品详情页套图: 五屏商详长图 */
        DETAIL_PAGE_SET("商品详情页套图", ModelType.IMAGE),
        /** 图片设计: 按文字描述与可选参考图生成单张图片 */
        IMAGE_DESIGN("图片设计", ModelType.IMAGE),
        /** 图生视频: 商品图生成视频物料 */
        VIDEO_GENERATE("图生视频", ModelType.VIDEO);

        /**
         * 场景展示名
         */
        private final String value;

        /**
         * 场景所属模型能力类型
         */
        private final ModelType modelType;
    }

    /**
     * AI 生成任务状态
     *
     * <p>任务在本平台的流转态; 供应商侧生成态另由 providerStatus 快照承载</p>
     */
    @Getter
    @AllArgsConstructor
    public enum TaskStatus implements IEnum<Integer> {

        /** 待扣减/提交 */
        PENDING(0, "待生成"),
        /** 已扣减并提交供应商, 生成中 */
        GENERATING(1, "生成中"),
        /** 已出图待转存我方存储 */
        STORING(4, "转存中"),
        /** 生成成功 */
        SUCCESS(2, "生成成功"),
        /** 生成失败(含审核不通过与超时) */
        FAILED(3, "生成失败"),
        /** 视频已领取首次提交权 */
        SUBMITTING(5, "提交中"),
        /** 视频受理状态待核对 */
        ACCEPTANCE_UNKNOWN(6, "受理待核对"),
        /** 视频交付需要人工复核 */
        DELIVERY_REVIEW(7, "交付待核对"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按状态码取枚举
         *
         * @param code 状态码
         * @return 匹配枚举, 未匹配返回 null
         */
        public static TaskStatus getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }

        /**
         * 是否终态
         *
         * @return 成功或失败均为终态
         */
        public boolean isTerminal() {
            return this == SUCCESS || this == FAILED;
        }
    }

    /**
     * AI 视频批次整体状态
     *
     * <p>只读聚合状态, 不落库; 由批次内子任务状态实时推导</p>
     */
    @Getter
    @AllArgsConstructor
    public enum BatchStatus {

        /** 处理中 */
        PROCESSING("处理中"),
        /** 全部成功 */
        SUCCESS("全部成功"),
        /** 部分成功 */
        PARTIAL_SUCCESS("部分成功"),
        /** 全部失败 */
        FAILED("全部失败"),
        ;

        private final String value;
    }

    /**
     * AI 生成任务业务类型
     *
     * <p>任务与调用日志共用一张表, 按类型区分生图/生视频等产出介质</p>
     */
    @Getter
    @AllArgsConstructor
    public enum TaskBizType implements IEnum<String> {

        /** 生图 */
        IMAGE("IMAGE","生图"),
        /** 生视频 */
        VIDEO("VIDEO","生视频"),
        ;

        /**
         * 状态码
         */
        @EnumValue
        @JsonValue
        private final String code;
        /**
         * 类型展示名
         */
        private final String value;
    }

    /**
     * AI 调用日志状态
     *
     * <p>与运营日志原型对齐; 重试不单列状态, 由日志行的 retried 标记承载</p>
     */
    @Getter
    @AllArgsConstructor
    public enum TaskCallLogStatus implements IEnum<Integer> {

        /** 调用成功 */
        SUCCESS(1, "成功"),
        /** 调用失败 */
        FAILED(2, "失败"),
        /** 调用超时 */
        TIMEOUT(3, "超时"),
        /** 内容审核拦截 */
        REVIEW_BLOCKED(4, "审核拦截"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按状态码取枚举
         *
         * @param code 状态码
         * @return 匹配枚举, 未匹配返回 null
         */
        public static TaskCallLogStatus getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 生图供应商任务状态
     *
     * <p>与供应商返回的状态值对齐, 由供应商通道实现负责映射</p>
     */
    @Getter
    @AllArgsConstructor
    public enum ImageDrawStatus {

        /** 生成中 */
        GENERATING("生成中"),
        /** 生成成功 */
        SUCCESS("生成成功"),
        /** 生成失败 */
        FAILED("生成失败"),
        /** 安全审核不通过 */
        REVIEW_REJECTED("安全审核不通过"),
        ;

        /**
         * 状态展示名
         */
        private final String value;
    }

    /**
     * 生视频供应商任务状态
     *
     * <p>与供应商 genStatus 对齐, 由视频供应商通道归一</p>
     */
    @Getter
    @AllArgsConstructor
    public enum VideoDrawStatus {

        /** 生成中 */
        GENERATING(0, "生成中"),
        /** 生成成功 */
        SUCCESS(1, "生成成功"),
        /** 生成失败 */
        FAILED(2, "生成失败"),
        ;

        /**
         * 状态码
         */
        private final Integer code;

        /**
         * 状态展示名
         */
        private final String value;
    }

    /**
     * AI 图片与视频价格档位
     *
     * <p>仅作档位标识, 具体模型成本与平台售价以价格配置表为准</p>
     */
    public enum MediaPriceCode {

        /** 场景图 */
        SCENE,
        /** 白底图（商品图文广告图） */
        WHITE_BG,
        /** 商品主图套图 */
        MAIN_IMAGE_SET,
        /** 商品详情页套图 */
        DETAIL_PAGE_SET,
        /** 图片设计 */
        IMAGE_DESIGN,
        /** 图生视频: 720P */
        VIDEO_720P,
        /** 图生视频: 1080P */
        VIDEO_1080P;
    }
}