package com.newzkl.platform.base.biz.ai.model.event;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 生成任务事件
 *
 * <p>生图/生视频任务创建成功后投递, 一次任务一条; 供 BI 侧统计调用次数与生成内容数量</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiGenerateEvent implements Serializable {

    /**
     * 业务类型(生图/生视频)
     */
    private AiEnum.TaskBizType bizType;

    /**
     * 本平台任务号(消费端幂等键)
     */
    private String taskNo;

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 使用的模型 ID
     */
    private Long modelId;

    /**
     * 场景代码
     */
    private String scene;

    /**
     * 计费数量
     * @ext 图片按张, 视频按个
     */
    private Integer quantity;

    /**
     * 业务发生时间(任务创建时刻)
     */
    private LocalDateTime occurredAt;
}
