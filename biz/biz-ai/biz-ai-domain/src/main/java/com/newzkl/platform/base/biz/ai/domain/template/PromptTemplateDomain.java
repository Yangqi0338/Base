package com.newzkl.platform.base.biz.ai.domain.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.PromptTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCode;
import com.newzkl.platform.base.biz.ai.model.model.AiModelType;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplatePageQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRes;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateStatusReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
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
    @Transactional
    public Long save(PromptTemplateCreateReq req) {
        validate(req.getType(), req.getSceneCodes());
        if (req.getSceneCodes().stream().distinct().count() != req.getSceneCodes().size()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "AI 使用场景不可重复");
        }
        PromptTemplateDTO template = PromptTemplateDTO.builder()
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
    public Page<PromptTemplateRes> page(PromptTemplatePageQuery query) {
        return TransferUtils.transferPage(repository.page(query), PromptTemplateRes.class);
    }

    /**
     * 查询 AI 使用场景下的推荐模板
     *
     * @param query 推荐条件
     * @return 推荐模板
     */
    public List<PromptTemplateRes> recommend(PromptTemplateRecommendQuery query) {
        validate(query.getType(), List.of(query.getSceneCode()));
        return repository.findRecommendations(query.getType(), query.getSceneCode()).stream()
                .map(item -> TransferUtils.transfer(item, PromptTemplateRes.class)).toList();
    }

    /**
     * 启用模板
     *
     * @param req 模板主键
     */
    public void enable(PromptTemplateStatusReq req) {
        repository.updateStatus(req.getId(), 1);
    }

    /**
     * 停用模板
     *
     * @param req 模板主键
     */
    public void disable(PromptTemplateStatusReq req) {
        repository.updateStatus(req.getId(), 0);
    }

    /**
     * 逻辑删除模板
     *
     * @param req 模板主键
     */
    public void delete(PromptTemplateStatusReq req) {
        repository.delete(req.getId());
    }

    private void validate(String type, List<String> sceneCodes) {
        AiModelType expectedType = switch (type) {
            case IMAGE_PROMPT -> AiModelType.IMAGE;
            case VIDEO_PROMPT -> AiModelType.VIDEO;
            default -> throw new PlatformException(BaseErrorCode.PARAM.getCode(), "不支持的提示词模板类型");
        };
        if (sceneCodes == null || sceneCodes.isEmpty()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "至少关联一个 AI 使用场景");
        }
        for (String sceneCode : sceneCodes) {
            AiModelSceneCode code;
            try {
                code = AiModelSceneCode.valueOf(sceneCode);
            } catch (IllegalArgumentException e) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "不支持的 AI 使用场景");
            }
            if (code.getModelType() != expectedType) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "提示词类型与 AI 使用场景不匹配");
            }
        }
    }
}
