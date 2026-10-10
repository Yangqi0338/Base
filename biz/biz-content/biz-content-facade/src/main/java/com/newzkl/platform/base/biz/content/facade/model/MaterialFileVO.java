package com.newzkl.platform.base.biz.content.facade.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 素材文件回读视图
 *
 * <p>跨域只暴露归属校验与登记所需的最小字段, 屏蔽素材域内对象键与存储实现</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialFileVO {

    /**
     * 存储对象键
     * @ext 由平台存储域剥离域名后得到
     */
    private String key;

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