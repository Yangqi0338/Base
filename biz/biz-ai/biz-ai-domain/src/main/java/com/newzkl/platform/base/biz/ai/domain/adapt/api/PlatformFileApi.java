package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.storage.PlatformFileMeta;

/**
 * 平台存储文件回读校验端口
 *
 * <p>素材库已迁出本域, 本端口只保留生成链路所需的能力: 回读并确认地址属于平台存储域</p>
 *
 * @author Reach
 */
public interface PlatformFileApi {

    /**
     * 校验文件地址并回读文件信息
     *
     * <p>地址不属于平台存储域、对象不存在或存储侧不可访问时抛业务异常</p>
     *
     * @param url 文件地址
     * @return 服务端认定的文件大小与格式
     */
    PlatformFileMeta verify(String url);
}