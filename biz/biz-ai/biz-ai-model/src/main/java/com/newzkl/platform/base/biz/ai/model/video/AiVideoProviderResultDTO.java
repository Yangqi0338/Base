package com.newzkl.platform.base.biz.ai.model.video;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 视频供应商调用结果
 */
@Data
@NoArgsConstructor
public class AiVideoProviderResultDTO {

    /**
     * 供应商任务号
     */
    private Long providerTaskId;

    /**
     * 供应商调用追踪号
     */
    private String traceId;

    /**
     * 供应商状态
     * @ext 由供应商 genStatus 归一
     */
    private AiEnum.VideoDrawStatus status;

    /**
     * 是否已知受理
     */
    private boolean accepted;

    /**
     * 是否明确拒绝且未受理
     */
    private boolean rejected;

    /**
     * 是否临时未受理、可稍后重试
     * @ext 供应商队列满等临时拒绝, 未建立供应商任务
     */
    private boolean retryable;

    /**
     * 供应商产出明细
     */
    private List<AiVideoResultDTO> results;

    /**
     * 供应商错误码或失败原因
     */
    private String errorCode;
}
