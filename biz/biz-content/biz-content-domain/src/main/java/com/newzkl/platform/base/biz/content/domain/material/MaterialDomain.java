package com.newzkl.platform.base.biz.content.domain.material;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.req.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.req.ProjectSaveReq.ProjectVideoReq;
import com.newzkl.platform.base.biz.content.model.req.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialUploadRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialVideoInfo;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;

import java.util.List;

/**
 * 素材库管理
 *
 * <p>素材按账号隔离，上传、分页、详情、编辑与删除的读写条件都带账号 ID</p>
 *
 * @author Reach
 */
public interface MaterialDomain {

    /**
     * AI 视频素材展示名前缀
     */
    private static final String AI_VIDEO_NAME_PREFIX = "AI视频-";

    /**
     * 素材地址已存在时的失败原因
     * @ext 与 {@link #save} 的预检文案保持一致
     */
    private static final String MATERIAL_EXISTS_REASON = "素材已存在";

    /**
     * 复制或创建视频素材
     *
     * <p>同账号、同业务类型下按地址复用素材。同业务类型换地址时，若新地址未被使用，更新原素材</p>
     *
     * @param accountId 当前账号 ID
     * @param targetBizType 目标业务类型
     * @param materialId 源素材 ID，可空
     * @param url 视频地址，可空；有值时优先于源素材地址
     * @return 目标视频素材，未指定账号或目标业务类型时返回 null
     */
    MaterialVideoVO copyOrCreateVideo(Long accountId, MaterialEnum.BizType targetBizType,
                                      Long materialId, String url);

    /**
     * 上传商品短视频素材并绑定多个 SPU
     *
     * <p>媒体类型固定视频、来源固定本地上传、业务类型固定商品短视频;
     * 素材登记成功后按 spuIdList 建立多对多关联</p>
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @return 成功与失败明细
     * @throws BusinessException 媒体类型非法、容量已满或商品不合法时抛出
     */
    MaterialUploadRes uploadSpuVideo(Long accountId, SpuVideoUploadReq req);

    /**
     * 通过商品短视频审核
     *
     * @param materialId 素材主键
     */
    void passAudit(Long materialId);

    /**
     * 拒绝商品短视频审核
     *
     * @param materialId 素材主键
     * @param reason 拒绝原因
     */
    void refuseAudit(Long materialId, String reason);

    /**
     * 通过商品当前关联的视频素材
     *
     * @param spuId 商品主键
     */
    void passSpuVideos(Long spuId);

    /**
     * 转存 AI 生成视频为商品短视频素材并关联商品
     *
     * @param accountId  账号 ID
     * @param spuId      关联商品 ID
     * @param taskNo     AI 生成任务号
     * @param url        原片视频地址
     * @param durationMs 视频时长(毫秒)
     */
    @Transactional(rollbackFor = Exception.class)
    public void importAiSpuVideo(Long accountId, Long spuId, String taskNo, String url, Integer durationMs) {
        MaterialUploadReq req = new MaterialUploadReq(MaterialEnum.MediaType.VIDEO,
                List.of(new MaterialUploadItemReq(url, AI_VIDEO_NAME_PREFIX + taskNo, null, null,
                        null, null, durationMs, null)),
                MaterialEnum.BizType.SPU_VIDEO, taskNo);
        MaterialUploadRes result = save(accountId, req, MaterialEnum.Source.AI);
        appendSpuVideoRelations(accountId, spuId, List.of(importMaterialId(accountId, url, result)));
    }

    /**
     * 取导入后的素材主键, 已存在同业务同地址素材时复用
     *
     * @param accountId 账号 ID
     * @param url       原片地址
     * @param result    素材登记结果
     * @return 素材主键
     * @throws BusinessException 登记失败且无法复用已有素材时抛出
     */
    private Long importMaterialId(Long accountId, String url, MaterialUploadRes result) {
        if (CollUtil.isNotEmpty(result.getMaterials())) {
            return result.getMaterials().get(0).getId();
        }
        String reason = CollUtil.isEmpty(result.getFailures()) ? "素材登记失败"
                : result.getFailures().get(0).getReason();
        if (MATERIAL_EXISTS_REASON.equals(reason)) {
            MaterialDTO existing = repository.findByUrl(accountId, MaterialEnum.BizType.SPU_VIDEO, url);
            if (existing != null) {
                return existing.getId();
            }
        }
        throw new BusinessException(BaseErrorCode.PARAM, reason);
    }

    /**
     * 上传素材
     *
     * <p>请求携带来源业务号即按 AI 生成登记, 否则为本地上传, 两条口径共享全部校验、容量与幂等规则</p>
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @return 成功与失败明细
     * @throws BusinessException 媒体类型非法、批量超限或容量已满时抛出
     */
    MaterialUploadRes upload(Long accountId, MaterialUploadReq req);

    /**
     * 分页查询素材
     *
     * @param query     媒体类型与分页条件
     * @return 素材分页
     */
    Page<MaterialRes> page(MaterialQuery query);

    /**
     * 业务素材分页 (素材字段 + 关联商品平展)
     *
     * @param accountId 账号 ID
     * @param query     媒体类型、业务类型与分页条件; bizType 必填
     * @return 业务素材分页
     * @throws BusinessException bizType 为空时抛出
     */
    Page<MaterialBizRes> businessPage(Long accountId, MaterialQuery query);

    /**
     * 查询素材详情
     *
     * @param query 能唯一定位素材的查询条件
     * @return 素材详情，业务素材附带关联业务标识
     * @throws BusinessException 素材不存在或不符合查询条件时抛出
     */
    MaterialRes detail(MaterialQuery query);

    /**
     * 按主键查询素材详情
     *
     * @param id 素材主键
     * @return 素材详情，业务素材附带关联业务标识
     * @throws BusinessException 素材不存在时抛出
     */
    MaterialRes detail(Long id);

    /**
     * 分页查询商品短视频审核数据
     *
     * @param query 审核条件
     * @return 审核分页
     */
    Page<MaterialRes> auditPage(MaterialQuery query);

    /**
     * 编辑素材
     *
     * <p>沿用素材原媒体类型、来源与业务类型, 地址重新回读校验, 商品绑定保持原样</p>
     *
     * @param accountId 账号 ID
     * @param req       素材业务号与编辑内容
     * @throws BusinessException 素材不存在、地址重复或媒体校验失败时抛出
     */
    void edit(Long accountId, MaterialEditReq req);

    /**
     * 解除素材与指定商品的关联
     *
     * @param accountId 供应商账号
     * @param materialNo 素材业务号
     * @param spuIds 商品主键列表
     */
    void unbindSpuVideos(Long accountId, String materialNo, List<Long> spuIds);

    /**
     * 批量逻辑删除素材
     *
     * <p>整批校验通过后一次性删除, 任一素材不存在或已被业务引用则整批失败</p>
     *
     * @param accountId   账号 ID
     * @param materialNos 素材业务号列表, 重复业务号按一条处理
     * @throws BusinessException 素材不存在或不属于当前账号、已被业务引用时抛出
     */
    void delete(Long accountId, List<String> materialNos);

    /**
     * 为商品追加多个短视频关联
     *
     * @param accountId 当前账号 ID
     * @param spuId 商品 ID
     * @param materialIds 已校验的商品短视频 ID，按展示顺序
     */
    void appendSpuVideoRelations(Long accountId, Long spuId, List<Long> materialIds);

    /**
     * 查素材关联的业务主键列表
     *
     * @param materialId 素材主键
     * @return 业务主键列表, 按关联顺序
     */
    List<Long> businessKeysOfMaterial(Long materialId);

    /**
     * 判断素材是否仍被任一业务对象引用
     *
     * @param materialId 素材主键
     * @return 被引用返回 true
     */
    boolean bound(Long materialId);

    /**
     * 查询商品关联的短视频素材
     *
     * @param spuId 商品主键
     * @return 按关联顺序排列的视频素材
     */
    List<MaterialVideoVO> listSpuVideos(Long spuId);

    /**
     * 登记并关联新增项目的视频
     *
     * @param accountId 当前账号 ID
     * @param projectId 项目主键
     * @param videos 项目视频列表
     */
    void addProjectVideos(Long accountId, Long projectId, List<ProjectVideoReq> videos);

    /**
     * 替换项目的视频关联
     *
     * @param accountId 当前账号 ID
     * @param projectId 项目主键
     * @param videos 项目视频列表，null 表示不修改，空列表表示清空
     */
    void replaceProjectVideos(Long accountId, Long projectId, List<ProjectVideoReq> videos);

    /**
     * 删除项目的视频关联
     *
     * @param projectId 项目主键
     */
    void deleteProjectVideos(Long projectId);

    /**
     * 查询项目视频
     *
     * @param projectId 项目主键
     * @return 按关联顺序排列的视频
     */
    List<MaterialVideoInfo> listProjectVideos(Long projectId);
}
