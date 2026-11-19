package com.newzkl.platform.base.biz.ai.infrastructure.showvideos;

/**
 * 视频供应商异步队列已满
 *
 * <p>提交未被受理, 队列释放后可安全重新提交</p>
 */
public class VideoQueueFullException extends RuntimeException {

    public VideoQueueFullException(String message) {
        super(message);
    }
}
