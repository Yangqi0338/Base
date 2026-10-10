package com.newzkl.platform.base.biz.content.domain.adapt.api;

import com.newzkl.platform.base.biz.content.model.material.MaterialFileMeta;

/**
 * 素材文件回读校验端口
 *
 * <p>前端直传平台存储后仅提交地址, 由本端口回读确认文件真实存在且属于平台存储域</p>
 *
 * @author Reach
 */
public interface MaterialFileApi {

    /**
     * 校验素材地址并回读文件信息
     *
     * <p>地址不属于平台存储域、对象不存在或存储侧不可访问时抛业务异常</p>
     *
     * @param url 素材地址
     * @return 服务端认定的对象键、大小与格式
     */
    MaterialFileMeta verify(String url);
}