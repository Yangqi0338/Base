package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;
/**
 * 视频产物转存参数
 */
@Data
public class AiVideoTransferCommand {
    /**
     * 平台任务号
     */
    private String taskNo;
    /**
     * 产物序号
     */
    private int index;
    /**
     * 是否转存封面
     */
    private boolean cover;
    /**
     * 供应商原始地址
     */
    private String sourceUrl;
}
