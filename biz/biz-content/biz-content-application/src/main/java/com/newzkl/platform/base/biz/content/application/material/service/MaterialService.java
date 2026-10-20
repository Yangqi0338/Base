package com.newzkl.platform.base.biz.content.application.material.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.model.material.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.material.MaterialRes;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadRes;
import com.newzkl.platform.base.biz.content.model.material.SpuVideoUploadReq;

/**
 * 素材库用例
 *
 * <p>对外表达图片库与视频库所需的三个动作: 上传、翻页、删除</p>
 *
 * @author Reach
 */
public interface MaterialService {

    /**
     * 上传素材
     *
     * <p>请求携带来源业务号即按 AI 生成登记, 否则为本地上传</p>
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @return 成功与失败明细
     */
    MaterialUploadRes upload(Long accountId, MaterialUploadReq req);

    /**
     * 上传商品短视频素材
     *
     * <p>媒体类型固定为视频, 来源固定为商品短视频, 供 SPU 绑定选择</p>
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @return 成功与失败明细
     */
    MaterialUploadRes uploadSpuVideo(Long accountId, SpuVideoUploadReq req);

    /**
     * 分页查询素材
     *
     * @param accountId 账号 ID
     * @param query     媒体类型与分页条件
     * @return 素材分页
     */
    Page<MaterialRes> page(Long accountId, MaterialQuery query);

    /**
     * 逻辑删除素材
     *
     * @param accountId  账号 ID
     * @param materialNo 素材业务号
     */
    void delete(Long accountId, String materialNo);
}