package com.newzkl.platform.base.biz.content.domain.adapt.api;

/**
 * 素材业务事件出站端口
 */
public interface MaterialMessageApi {

    /**
     * 发布素材展示信息编辑事件
     *
     * @param materialId 素材主键
     */
    void publishEdit(Long materialId);
}
