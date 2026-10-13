package com.newzkl.platform.base.biz.content.application.material.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.model.material.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.material.MaterialRes;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadRes;

/**
 * 素材库用例
 *
 * <p>对外表达图片库与视频库所需的四个动作: 本地上传、AI 导入、翻页、删除</p>
 *
 * @author Reach
 */
public interface MaterialService {

    /**
     * 上传素材
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @return 成功与失败明细
     */
    MaterialUploadRes upload(Long accountId, MaterialUploadReq req);

    /**
     * 导入 AI 生成素材
     *
     * @param accountId 账号 ID
     * @param req       导入请求
     * @return 成功与失败明细
     */
    MaterialUploadRes importAi(Long accountId, MaterialUploadReq req);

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