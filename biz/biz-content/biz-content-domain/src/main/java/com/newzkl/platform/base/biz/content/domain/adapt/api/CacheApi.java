package com.newzkl.platform.base.biz.content.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;

import java.util.List;

/**
 * 素材商品访问缓存端口
 */
public interface CacheApi {

    /**
     * 查询最近访问的商品
     *
     * @param accountId 账号ID
     * @param mediaType 媒体类型
     * @param folderId  文件夹ID
     * @param limit     返回上限
     * @return 最近访问的商品ID列表
     */
    List<Long> listRecentSpuIds(Long accountId, MaterialEnum.MediaType mediaType, Long folderId, int limit);

    /**
     * 记录商品访问
     *
     * @param accountId 账号ID
     * @param mediaType 媒体类型
     * @param folderId  文件夹ID
     * @param spuIds    商品ID列表
     */
    void recordSpuAccess(Long accountId, MaterialEnum.MediaType mediaType, Long folderId, List<Long> spuIds);
}
