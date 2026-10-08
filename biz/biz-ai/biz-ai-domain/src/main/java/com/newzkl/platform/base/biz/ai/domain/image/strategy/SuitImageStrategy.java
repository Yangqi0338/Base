package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 商品套图策略
 *
 * <p>一次任务自动拆出主图(场景图) + 详情图 + 卖点图, A+ 图与两个参考图列表按供应商指定;
 * 系统默认注入 1 张主图、2 张详情图、1 张卖点图、英语文案; 按张数计费(A+ 单价更高)</p>
 */
@Component
public class SuitImageStrategy implements AiImageSceneStrategy {

    private static final String DEFAULT_RATIO = "1:1";
    private static final String DEFAULT_RESOLUTION = "2K";
    private static final String DEFAULT_LANGUAGE = "en";
    /**
     * 主图(场景图)默认张数
     */
    private static final int DEFAULT_SCENE_COUNT = 1;
    /**
     * 详情图默认张数
     */
    private static final int DEFAULT_DETAIL_COUNT = 2;
    /**
     * 卖点图默认张数
     */
    private static final int DEFAULT_SELL_POINT_COUNT = 1;
    /**
     * A+ 图默认张数(不生成)
     */
    private static final int DEFAULT_APLUS_COUNT = 0;

    @Override
    public AiImageScene scene() {
        return AiImageScene.SUIT;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req, String itemDescription) {
        if (StrUtil.isBlank(itemDescription)) {
            throw new BusinessException(BaseErrorCode.PARAM, "商品描述不能为空");
        }
        AiImageSuitSpec input = req.getSuit();
        int sellPointCount = orDefault(input != null ? input.sellPointImgCount() : null, DEFAULT_SELL_POINT_COUNT);
        // 卖点图参考图数量必须与卖点图张数一致, 否则供应商直接拒绝
        List<String> sceneRefImages = input != null ? input.sceneRefImageUrls() : null;
        if (CollUtil.isNotEmpty(sceneRefImages) && sceneRefImages.size() != sellPointCount) {
            throw new BusinessException(BaseErrorCode.PARAM, "卖点图参考图数量需与卖点图张数一致");
        }
        // TODO 联调确认 A+ 参考图规则: 文档表述含糊(参考图数量与 aplusNum/aplusProNum 生成张数一致), 暂不校验
        AiImageSuitSpec spec = new AiImageSuitSpec(
                orDefault(input != null ? input.sceneImgCount() : null, DEFAULT_SCENE_COUNT),
                sellPointCount,
                orDefault(input != null ? input.detailImgNonWhiteBgCount() : null, DEFAULT_DETAIL_COUNT),
                orDefault(input != null ? input.detailImgWhiteBgCount() : null, DEFAULT_APLUS_COUNT),
                orDefault(input != null ? input.aplusNum() : null, DEFAULT_APLUS_COUNT),
                orDefault(input != null ? input.aplusProNum() : null, DEFAULT_APLUS_COUNT),
                input != null && Boolean.TRUE.equals(input.aplusProGenMobile()),
                sceneRefImages,
                input != null ? input.aplusRefImageUrls() : null,
                StrUtil.blankToDefault(input != null ? input.outputLanguage() : null, DEFAULT_LANGUAGE));
        return new AiImageDrawCommand(
                req.getModelId(), AiImageScene.SUIT,
                req.getImageUrls(),
                req.getItemTitle(),
                itemDescription,
                null,
                spec,
                null,
                StrUtil.blankToDefault(req.getRatio(), DEFAULT_RATIO),
                StrUtil.blankToDefault(req.getResolution(), DEFAULT_RESOLUTION));
    }

    /**
     * 张数兜底
     *
     * @param value        供应商入参
     * @param defaultValue 系统默认值
     * @return 非空入参原样返回, 否则默认值
     */
    private static int orDefault(Integer value, int defaultValue) {
        return value != null ? value : defaultValue;
    }
}
