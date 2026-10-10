package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;
import java.util.List;

/**
 * 视频供应商调用结果
 */
@Data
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
     */
    private Integer statusValue;
    /**
     * 是否已知受理
     */
    private boolean accepted;
    /**
     * 是否明确拒绝且未受理
     */
    private boolean rejected;
    /**
     * 供应商产出明细
     */
    private List<AiVideoResultDTO> results;
    /**
     * 供应商错误码
     */
    private String errorCode;
}
