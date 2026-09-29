package com.newzkl.platform.base.biz.ai.model.image;

import java.util.List;

/**
 * 商品套图专属参数
 *
 * <p>从绘制请求/指令中拆出, 避免通用字段被套图的十来个参数稀释</p>
 *
 * @param sceneImgCount            场景图(主图)张数
 * @param sellPointImgCount        卖点图张数
 * @param detailImgNonWhiteBgCount 非白底细节图张数
 * @param detailImgWhiteBgCount    白底细节图张数
 * @param aplusNum                 普通 A+ 图张数
 * @param aplusProNum              高级 A+ 图(电脑端)张数
 * @param aplusProGenMobile        是否生成高级 A+ 图手机端
 * @param sceneRefImageUrls        卖点图参考图地址列表
 * @param aplusRefImageUrls        A+ 图参考图地址列表
 * @param outputLanguage           卖点文案输出语言码
 */
public record AiImageSuitSpec(
        Integer sceneImgCount,
        Integer sellPointImgCount,
        Integer detailImgNonWhiteBgCount,
        Integer detailImgWhiteBgCount,
        Integer aplusNum,
        Integer aplusProNum,
        Boolean aplusProGenMobile,
        List<String> sceneRefImageUrls,
        List<String> aplusRefImageUrls,
        String outputLanguage) {
}
