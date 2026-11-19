package com.newzkl.platform.base.biz.content.facade;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.facade.model.*;

import java.util.List;

/**
 * 素材关联跨域服务
 *
 * <p>提供商品短视频查询与营销视频追加关联能力</p>
 *
 * @author KC
 */
public interface MaterialFacade {

    /**
     * 准备商品营销短视频素材
     *
     * @param command 当前账号、可选素材 ID 与视频地址
     * @return 商品短视频素材，其他业务素材按业务类型复制或复用
     */
    MaterialVideoVO prepareSpuVideo(MaterialSpuVideoBindRpcCommand command);

    /**
     * 为商品追加已准备的营销短视频关联
     *
     * @param command 当前账号、商品 ID 与有序素材 ID 列表
     */
    void appendSpuVideoRelations(MaterialSpuVideoRelationsRpcCommand command);

    /**
     * 查询 SPU 绑定的短视频
     *
     * @param query 查询入参(SPU 主键)
     * @return 短视频列表, 未绑定返回空列表
     */
    List<MaterialVideoVO> listSpuVideos(MaterialSpuVideoRpcQuery query);

    /**
     * 批量判断哪些 SPU 已绑定短视频
     *
     * @param query 查询入参(SPU 主键列表)
     * @return 已绑定短视频的 SPU 主键列表
     */
    List<Long> spuIdsWithVideos(MaterialSpuIdsRpcQuery query);

    /**
     * 校验素材地址并回读文件信息
     *
     * @param query 查询入参(素材地址)
     * @return 服务端认定的对象键、大小与格式
     */
    MaterialFileVO verify(MaterialFileRpcQuery query);

    /**
     * 批量判定 AI 来源业务号是否已登记为素材
     *
     * @param query 查询入参
     * @return 已登记的业务号集合, 去重
     */
    List<String> registeredSourceBizNos(MaterialFileRpcQuery1 query);

    /**
     * 转存 AI 生成视频为商品短视频素材并关联商品
     *
     * @param command 当前账号、商品、任务号、原片地址与时长
     */
    void importAiSpuVideo(MaterialAiVideoImportRpcCommand command);

    /**
     * 通过商品当前关联的视频素材
     *
     * @param command 商品主键
     */
    void passSpuVideos(MaterialAuditReq command);

    /**
     * 查询供应商素材业务分页
     *
     * @param query 供应商、素材筛选和分页条件
     * @return 素材及关联商品分页
     */
    Page<MaterialBusinessItemRpcVO> businessPage(MaterialBusinessPageRpcQuery query);
}
