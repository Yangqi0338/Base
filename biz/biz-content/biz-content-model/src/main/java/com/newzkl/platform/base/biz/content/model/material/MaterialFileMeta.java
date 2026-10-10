package com.newzkl.platform.base.biz.content.model.material;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 素材文件回读校验结果
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialFileMeta {

    /**
     * 存储对象键
     * @ext 由平台存储域剥离域名后得到
     */
    private String key;

    /**
     * 文件大小(字节)
     * @ext 服务端回读值, 覆盖前端上报值
     */
    private Long sizeBytes;

    /**
     * 文件格式
     * @ext 存储侧返回的媒体类型或对象键扩展名
     */
    private String format;
}