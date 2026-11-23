package com.newzkl.platform.base.biz.ai.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 任务完成事件
 *
 * <p>生图/生视频任务转入成功终态或标题生成成功后投递, 一次任务一条;
 * 供跑马灯动态按"已生成"口径落行, 任务失败/拦截/超时不投递</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiTaskFinishEvent implements Serializable {

    /**
     * 本平台任务号(标题无任务号, 为调用级雪花号; 消费端幂等键成分)
     */
    private String taskNo;

    /**
     * 账号 ID(发起任务的供应商账号)
     */
    private Long accountId;

    /**
     * 场景代码
     * @ext 生图/生视频取 {@code AiEnum.ModelSceneCode} name, 标题固定 PRODUCT_TITLE
     */
    private String scene;

    /**
     * 成功数量
     * @ext 生图为实际转存张数, 视频为实际交付条数, 标题为 1(一次调用)
     */
    private Integer quantity;

    /**
     * 关联商品 ID
     * @ext 视频任务从请求快照解析, 生图/标题暂无绑定传 null
     */
    private Long spuId;

    /**
     * 业务发生时间(任务成功时刻)
     */
    private LocalDateTime finishTime;

    /**
     * 标题生成场景代码
     */
    public static final String SCENE_TITLE = "PRODUCT_TITLE";
}
