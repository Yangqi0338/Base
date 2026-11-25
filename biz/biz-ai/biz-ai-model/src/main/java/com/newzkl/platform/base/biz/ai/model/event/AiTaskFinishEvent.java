package com.newzkl.platform.base.biz.ai.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 任务完成事件
 *
 * <p>生图与标题一次成功一条, 视频批次全部终态后一批一条; 供跑马灯动态按"已生成"口径落行,
 * 任务失败/拦截/超时不投递</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiTaskFinishEvent implements Serializable {

    /**
     * 本平台任务号
     * @ext 生图/标题为任务号; 视频为批次号, 与 batchNo 同值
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
     * @ext 生图为实际转存张数, 视频为批次成功条数, 标题为返回组数
     */
    private Integer quantity;

    /**
     * 关联商品 ID
     * @ext 生图从任务请求快照解析, 标题取请求选填值, 视频取批次商品
     */
    private Long spuId;

    /**
     * 业务发生时间(任务成功时刻)
     */
    private LocalDateTime finishTime;

    /**
     * 批次号
     * @ext 生图取任务所属批次号(单任务批次同值); 视频为批次号; 标题为空
     */
    private String batchNo;

    /**
     * 视频时长(秒)
     * @ext 视频批次完成事件使用, 其余场景为空
     */
    private Integer durationSeconds;

    /**
     * 标题生成场景代码
     */
    public static final String SCENE_TITLE = "PRODUCT_TITLE";
}
