package com.newzkl.platform.base.biz.content.application.material.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.req.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.res.MaterialUploadRes;
import com.newzkl.platform.base.biz.content.model.req.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.req.ProjectVideoUploadReq;

import java.util.List;

/**
 * 素材库用例
 *
 * <p>对外提供图片库与视频库的上传、翻页、详情、编辑和删除能力</p>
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
     * 上传项目视频素材并绑定项目
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @return 成功与失败明细
     */
    MaterialUploadRes uploadProjectVideo(Long accountId, ProjectVideoUploadReq req);

    /**
     * 分页查询素材
     *
     * @param accountId 账号 ID
     * @param query     媒体类型与分页条件
     * @return 素材分页
     */
    Page<MaterialRes> page(Long accountId, MaterialQuery query);

    /**
     * 业务素材分页 (附带关联商品)
     *
     * @param accountId 账号 ID
     * @param query     媒体类型、业务类型与分页条件; bizType 必填
     * @return 业务素材分页
     */
    Page<MaterialBizRes> businessPage(Long accountId, MaterialQuery query);

    /**
     * 查询素材详情
     *
     * @param accountId  账号 ID
     * @param materialNo 素材业务号
     * @return 素材详情
     */
    MaterialRes detail(Long accountId, String materialNo);

    /**
     * 编辑素材
     *
     * @param accountId 账号 ID
     * @param req       素材业务号与编辑内容
     */
    void edit(Long accountId, MaterialEditReq req);

    /**
     * 批量逻辑删除素材
     *
     * <p>整批校验通过后一次性删除, 任一素材不存在或已被业务引用则整批失败</p>
     *
     * @param accountId   账号 ID
     * @param materialNos 素材业务号列表
     */
    void delete(Long accountId, List<String> materialNos);
}
