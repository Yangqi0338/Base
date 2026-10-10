package com.newzkl.platform.base.biz.ai.model.storage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 平台存储文件回读结果
 *
 * <p>由存储回读端口返回, 只承载本域校验所需的属性, 不含对象键等登记信息</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlatformFileMeta {

    /**
     * 文件大小(字节)
     * @ext 服务端回读值, 覆盖调用方上报值
     */
    private Long sizeBytes;

    /**
     * 文件格式
     * @ext 存储侧返回的媒体类型或对象键扩展名
     */
    private String format;
}