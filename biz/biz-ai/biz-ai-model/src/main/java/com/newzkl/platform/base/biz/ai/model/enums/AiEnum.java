package com.newzkl.platform.base.biz.ai.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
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

        /** 经营助手（各身份通用，查数据库生成报表） */
        BI_ASSISTANT(1, "bi", "经营助手",
                "你好，我是经营助手。你可以用自然语言问我经营数据，比如「本月各品类销售额排行」「上周新增供应商数量」，我会生成报表并解读。"),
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
        /** URL 路径片段（/ai/chat/{pathPrefix}） */
        private final String pathPrefix;
        private final String value;
        /** 静态开场白（不调 AI，省 token，由 /ai/chat/opening 返回） */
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
    }

    /**
     * AI 模型能力类型
     */
    @Getter
    @AllArgsConstructor
    public enum ModelType {

        /** 生图 */
        IMAGE("生图"),
        /** 生视频 */
        VIDEO("生视频");

        /**
         * 类型展示名
         */
        private final String value;
    }

    /**
     * 模型运行状态
     */
    @Getter
    @AllArgsConstructor
    public enum ModelStatus {

        /** 运行中 */
        RUNNING(1, "运行中");

        /**
         * 状态码
         */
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

        /** 白底图: 商品白底主图生成 */
        WHITE_BG("白底图", ModelType.IMAGE),
        /** 场景图: 商品置于真实/创意场景 */
        SCENE("场景图", ModelType.IMAGE),
        /** 商品套图: 一次任务拆出主图/详情图组合 */
        SUIT("商品套图", ModelType.IMAGE),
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
     * AI 生成任务业务类型
     *
     * <p>任务与调用日志共用一张表, 按类型区分生图/生视频等产出介质</p>
     */
    @Getter
    @AllArgsConstructor
    public enum TaskBizType {

        /** 生图 */
        IMAGE("生图"),
        /** 生视频 */
        VIDEO("生视频"),
        ;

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
     * 商品类目
     *
     * <p>供应商按类目匹配背景风格; 编码为绘蛙接口约定值, 白底图生成当前固定取 OTHER</p>
     */
    @Getter
    @AllArgsConstructor
    public enum ImageClassify {

        /** 其他 */
        OTHER(1000, "其他"),
        /** 服饰 */
        CLOTHING(2000, "服饰"),
        /** 箱包 */
        BAG(3000, "箱包"),
        /** 鞋品 */
        SHOES(4000, "鞋品"),
        /** 婴童用品 */
        BABY(5000, "婴童用品"),
        /** 宠物 */
        PET(6000, "宠物"),
        /** 家居用品 */
        HOME(7000, "家居用品"),
        /** 美妆 */
        BEAUTY(8000, "美妆"),
        /** 3C数码 */
        DIGITAL(9000, "3C数码"),
        /** 电器 */
        APPLIANCE(10000, "电器"),
        /** 家具灯饰 */
        FURNITURE_LIGHTING(11000, "家具灯饰"),
        /** 食品厨具 */
        FOOD_KITCHEN(12000, "食品厨具"),
        /** 珠宝饰品 */
        JEWELRY(13000, "珠宝饰品"),
        /** 工业和农业 */
        INDUSTRY_AGRICULTURE(14000, "工业和农业"),
        ;

        /**
         * 供应商类目编码
         */
        @JsonValue
        private final Integer code;

        /**
         * 类目展示名
         */
        private final String value;
    }

    /**
     * AI 生图场景
     *
     * <p>对应供应商工作台的场景卡片, 一张商品图按场景产出不同用途的图片物料</p>
     */
    @Getter
    @AllArgsConstructor
    public enum ImageScene {

        /** 场景图: 商品置于真实/创意场景 */
        SCENE("场景图"),
        /** 商品套图: 一次任务拆出主图+详情图组合 */
        SUIT("商品套图"),
        /** 白底图: 白底商品图智能替换背景 */
        WHITE_BG("白底图"),
        ;

        /**
         * 场景展示名
         */
        private final String value;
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
     * 生图质量档位
     *
     * <p>供应商按档位匹配生成效果与模型成本, 序列化按供应商质量码</p>
     */
    @Getter
    @AllArgsConstructor
    public enum ImageTaskQuality {

        /** 均衡 */
        BALANCED(1, "均衡"),
        /** 效果更优 */
        PRO(2, "效果更优"),
        ;

        /**
         * 供应商质量码
         */
        @JsonValue
        private final Integer code;

        /**
         * 档位展示名
         */
        private final String value;

        /**
         * 按质量码取枚举
         *
         * @param code 质量码
         * @return 匹配枚举, 未匹配返回 null
         */
        public static ImageTaskQuality getByCode(Integer code) {
            if (code == null) {
                return null;
            }
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * AI 图片与视频价格档位
     *
     * <p>场景图与白底图为单档固定价, 仅商详套图分均衡/专业两档</p>
     */
    @Getter
    public enum MediaPriceCode {

        /** 场景图 */
        SCENE("0.30", "0.60"),
        /** 白底图（商品换背景） */
        WHITE_BG("0.30", "0.60"),
        /** 商详套图: 均衡档 */
        SUIT_BALANCED("0.40", "0.60"),
        /** 商详套图: 专业档 */
        SUIT_PRO("1.60", "2.00"),
        /** 图生视频: 720P */
        VIDEO_720P("1.30", "2.00"),
        /** 图生视频: 1080P */
        VIDEO_1080P("1.50", "2.00");

        /**
         * 初始模型成本
         */
        private final Money initialModelCost;

        /**
         * 初始平台售价
         */
        private final Money initialUnitPrice;

        MediaPriceCode(String modelCost, String unitPrice) {
            this.initialModelCost = Money.of(modelCost);
            this.initialUnitPrice = Money.of(unitPrice);
        }
    }
}