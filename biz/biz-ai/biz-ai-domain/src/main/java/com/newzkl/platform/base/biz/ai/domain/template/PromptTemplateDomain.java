package com.newzkl.platform.base.biz.ai.domain.template;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.PromptTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRes;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateStatusReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * AI 提示词模板管理
 *
 * <p>模板与场景关联的读写编排、事务边界在本服务, 仓储只承载单次持久化动作</p>
 */
@Service
@RequiredArgsConstructor
public class PromptTemplateDomain {

    private static final String IMAGE_PROMPT = "IMAGE_PROMPT";
    private static final String VIDEO_PROMPT = "VIDEO_PROMPT";

    private final PromptTemplateRepository repository;

    /**
     * 新增或编辑 AI 提示词模板
     *
     * @param req 模板内容
     * @return 模板主键
     */
    @Transactional(rollbackFor = Exception.class)
    public Long save(PromptTemplateCreateReq req) {
        validate(req.getType(), req.getSceneCodes());
        ThrowsException.isTrue(req.getSceneCodes().stream().distinct().count() != req.getSceneCodes().size(),
                BaseErrorCode.PARAM.getCode(), "AI 使用场景不可重复");
        List<String> sceneCodes = req.getSceneCodes().stream().distinct().toList();
        PromptTemplateDTO template = PromptTemplateDTO.builder()
                .id(req.getId())
                .templateCode(req.getTemplateCode())
                .type(req.getType())
                .sceneCodes(sceneCodes)
                .category(req.getCategory())
                .name(req.getName())
                .subtitle(req.getSubtitle())
                .content(req.getContent())
                .imageUrls(req.getImageUrls() == null ? List.of() : req.getImageUrls())
                .videos(req.getVideos() == null ? List.of() : req.getVideos())
                .status(req.getId() == null ? CommonEnum.YesOrNo.NO : null)
                .sort(req.getSort() == null ? 0 : req.getSort())
                .remark(req.getRemark())
                .version(1)
                .build();
        Long templateId = req.getId();
        if (templateId == null) {
            templateId = repository.insert(template);
        } else {
            updateTemplate(template);
        }
        replaceScenes(templateId, sceneCodes);
        return templateId;
    }

    /**
     * 分页查询 AI 提示词模板
     *
     * @param query 筛选与分页条件
     * @return 模板分页
     */
    public Page<PromptTemplateRes> page(PromptTemplateQuery query) {
        if (StrUtil.isNotBlank(query.getSceneCode())) {
            query.setIdList(repository.findTemplateIdsBySceneCode(query.getSceneCode()));
        }
        Page<PromptTemplateDTO> dtoPage = repository.page(query);
        fillSceneCodes(dtoPage.getRecords());
        Page<PromptTemplateRes> resPage = TransferUtils.transferPage(dtoPage, PromptTemplateRes.class);
        resPage.getRecords().forEach(PromptTemplateDomain::fillDefaultMaterials);
        return resPage;
    }

    /**
     * 查询 AI 使用场景下的推荐模板
     *
     * @param query 推荐条件
     * @return 推荐模板
     */
    public List<PromptTemplateRes> recommend(PromptTemplateRecommendQuery query) {
        validate(query.getType(), List.of(query.getSceneCode()));
        List<Long> templateIds = repository.findTemplateIdsBySceneCode(query.getSceneCode());
        if (templateIds.isEmpty()) {
            return List.of();
        }
        List<PromptTemplateDTO> templates = repository.findByTypeAndIds(
                query.getType(), templateIds, query.getCategory());
        fillSceneCodes(templates);
        return templates.stream().map(PromptTemplateDomain::toRes).toList();
    }

    /**
     * 启用模板
     *
     * @param req 模板主键
     */
    public void enable(PromptTemplateStatusReq req) {
        repository.updateStatus(req.getId(), CommonEnum.YesOrNo.YES);
    }

    /**
     * 停用模板
     *
     * @param req 模板主键
     */
    public void disable(PromptTemplateStatusReq req) {
        repository.updateStatus(req.getId(), CommonEnum.YesOrNo.NO);
    }

    /**
     * 逻辑删除模板
     *
     * @param req 模板主键
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(PromptTemplateStatusReq req) {
        repository.deleteById(req.getId());
        repository.deleteScenesByTemplateId(req.getId());
    }

    /**
     * 校验模板存在且模板编码不可修改, 成功后递增编辑版本
     *
     * @param template 待更新的模板
     */
    private void updateTemplate(PromptTemplateDTO template) {
        PromptTemplateDTO current = repository.findById(template.getId());
        ThrowsException.isTrue(current == null, BaseErrorCode.NODATA.getCode(), "提示词模板不存在");
        ThrowsException.isFalse(current.getTemplateCode().equals(template.getTemplateCode()),
                BaseErrorCode.PARAM.getCode(), "模板编码不可修改");
        template.setVersion(current.getVersion() == null ? 1 : current.getVersion() + 1);
        repository.update(template);
    }

    /**
     * 重建模板的场景关联
     *
     * @param templateId 模板主键
     * @param sceneCodes 场景编码
     */
    private void replaceScenes(Long templateId, List<String> sceneCodes) {
        repository.deleteScenesByTemplateId(templateId);
        sceneCodes.forEach(sceneCode -> repository.insertScene(templateId, sceneCode));
    }

    /**
     * 批量回填模板场景编码
     *
     * @param templates 模板列表
     */
    private void fillSceneCodes(List<PromptTemplateDTO> templates) {
        List<Long> templateIds = templates.stream().map(PromptTemplateDTO::getId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, List<String>> sceneCodes = templateIds.isEmpty()
                ? Map.of() : repository.findSceneCodesByTemplateIds(templateIds);
        templates.forEach(template -> template.setSceneCodes(sceneCodes.getOrDefault(template.getId(), List.of())));
    }

    /**
     * 转推荐结果并归一空素材
     *
     * @param template 模板数据
     * @return 推荐结果
     */
    private static PromptTemplateRes toRes(PromptTemplateDTO template) {
        PromptTemplateRes res = TransferUtils.transfer(template, PromptTemplateRes.class);
        fillDefaultMaterials(res);
        return res;
    }

    /**
     * 存量模板无素材时按空数组返回
     *
     * @param res 模板结果
     */
    private static void fillDefaultMaterials(PromptTemplateRes res) {
        if (res.getImageUrls() == null) {
            res.setImageUrls(List.of());
        }
        if (res.getVideos() == null) {
            res.setVideos(List.of());
        }
    }

    private void validate(String type, List<String> sceneCodes) {
        AiEnum.ModelType expectedType = switch (type) {
            case IMAGE_PROMPT -> AiEnum.ModelType.IMAGE;
            case VIDEO_PROMPT -> AiEnum.ModelType.VIDEO;
            default -> throw new BusinessException(BaseErrorCode.PARAM.getCode(), "不支持的提示词模板类型");
        };
        ThrowsException.isTrue(sceneCodes == null || sceneCodes.isEmpty(), BaseErrorCode.PARAM.getCode(), "至少关联一个 AI 使用场景");
        for (String sceneCode : sceneCodes) {
            AiEnum.ModelSceneCode code;
            try {
                code = AiEnum.ModelSceneCode.valueOf(sceneCode);
            } catch (IllegalArgumentException e) {
                throw new BusinessException(BaseErrorCode.PARAM.getCode(), "不支持的 AI 使用场景");
            }
            ThrowsException.isTrue(code.getModelType() != expectedType, BaseErrorCode.PARAM.getCode(), "提示词类型与 AI 使用场景不匹配");
        }
    }
}
