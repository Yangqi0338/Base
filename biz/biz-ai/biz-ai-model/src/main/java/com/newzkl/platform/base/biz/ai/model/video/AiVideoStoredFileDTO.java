package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;
/**
 * 视频产物存储结果
 */
@Data
public class AiVideoStoredFileDTO {
    /**
     * 我方对象键
     */
    private String key;
    /**
     * 我方地址
     */
    private String url;
    /**
     * 真实文件大小
     */
    private long sizeBytes;
    /**
     * 存储校验值
     */
    private String hash;
}
