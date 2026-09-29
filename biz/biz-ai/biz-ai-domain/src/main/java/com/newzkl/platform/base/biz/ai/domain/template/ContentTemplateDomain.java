package com.newzkl.platform.base.biz.ai.domain.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.ContentTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCode;
import com.newzkl.platform.base.biz.ai.model.model.AiModelType;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplatePageQuery;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateRes;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateStatusReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * AI 提示词模板管理
 */
@Service
@RequiredArgsConstructor
public class ContentTemplateDomain {

    private static final String IMAGE_PROMPT = "IMAGE_PROMPT";
    private static final String VIDEO_PROMPT = "VIDEO_PROMPT";

    private final ContentTemplateRepository repository;

    /**
     * 新增或编辑 AI 提示词模板
     *
     * @param req 模板内容
     * @return 模板主键
     */
    @Transactional
    public Long save(ContentTemplateCreateReq req) {
        validate(req.getType(), req.getSceneCodes());
        if (req.getSceneCodes().stream().distinct().count() != req.getSceneCodes().size()) {
            throw new BusinessException(BaseErrorCode.PARAM, "AI 使用场景不可重复");
        }
        ContentTemplateDTO template = ContentTemplateDTO.builder()
                .id(req.getId())
                .templateCode(req.getTemplateCode())
                .type(req.getType())
                .sceneCodes(req.getSceneCodes().stream().distinct().toList())
                .name(req.getName())
                .content(req.getContent())
                .status(req.getId() == null ? 0 : null)
                .sort(req.getSort() == null ? 0 : req.getSort())
                .remark(req.getRemark())
                .version(1)
                .build();
        if (req.getId() == null) {
            return repository.save(template);
        }
        repository.update(template);
        return req.getId();
    }

    /**
     * 分页查询 AI 提示词模板
     *
     * @param query 筛选与分页条件
     * @return 模板分页
     */
    public Page<ContentTemplateRes> page(ContentTemplatePageQuery query) {
        return TransferUtils.transferPage(repository.page(query), ContentTemplateRes.class);
    }

    /**
     * 查询 AI 使用场景下的推荐模板
     *
     * @param query 推荐条件
     * @return 推荐模板
     */
    public List<ContentTemplateRes> recommend(ContentTemplateRecommendQuery query) {
        validate(query.getType(), List.of(query.getSceneCode()));
        return repository.findRecommendations(query.getType(), query.getSceneCode()).stream()
                .map(item -> TransferUtils.transfer(item, ContentTemplateRes.class)).toList();
    }

    /**
     * 启用模板
     *
     * @param req 模板主键
     */
    public void enable(ContentTemplateStatusReq req) {
        repository.updateStatus(req.getId(), 1);
    }

    /**
     * 停用模板
     *
     * @param req 模板主键
     */
    public void disable(ContentTemplateStatusReq req) {
        repository.updateStatus(req.getId(), 0);
    }

    /**
     * 逻辑删除模板
     *
     * @param req 模板主键
     */
    public void delete(ContentTemplateStatusReq req) {
        repository.delete(req.getId());
    }

    private void validate(String type, List<String> sceneCodes) {
        AiModelType expectedType = switch (type) {
            case IMAGE_PROMPT -> AiModelType.IMAGE;
            case VIDEO_PROMPT -> AiModelType.VIDEO;
            default -> throw new BusinessException(BaseErrorCode.PARAM, "不支持的提示词模板类型");
        };
        if (sceneCodes == null || sceneCodes.isEmpty()) {
            throw new BusinessException(BaseErrorCode.PARAM, "至少关联一个 AI 使用场景");
        }
        for (String sceneCode : sceneCodes) {
            AiModelSceneCode code;
            try {
                code = AiModelSceneCode.valueOf(sceneCode);
            } catch (IllegalArgumentException e) {
                throw new BusinessException(BaseErrorCode.PARAM, "不支持的 AI 使用场景");
            }
            if (code.getModelType() != expectedType) {
                throw new BusinessException(BaseErrorCode.PARAM, "提示词类型与 AI 使用场景不匹配");
            }
        }
    }
}
