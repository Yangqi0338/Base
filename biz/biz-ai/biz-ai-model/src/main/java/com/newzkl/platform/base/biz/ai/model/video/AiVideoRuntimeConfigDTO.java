package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;
/**
 * 视频运行参数
 */
@Data
public class AiVideoRuntimeConfigDTO {
    /**
     * 查询间隔秒数
     */
    private int pollSeconds = 30;
    /**
     * 执行权占用秒数
     */
    private int leaseSeconds = 900;
    /**
     * 批次数量
     */
    private int batchSize = 20;
}
