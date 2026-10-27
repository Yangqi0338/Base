package com.newzkl.platform.base.biz.finance.application.purse;

import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.finance.model.purse.req.huifu.HuiFuEntUserApplyAccountReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PurseExt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 汇付开户影像资料契约测试
 *
 * <p>纯 JUnit 5 + Jackson, 不启动 Spring、不连库, 只锁 JSON 形态。覆盖:</p>
 * <ul>
 *   <li>{@code POST /huiFu/entOpenAccount} / {@code /huiFu/userOpenAccount} 入参扁平键</li>
 *   <li>{@code GET /huiFu/detail}、{@code POST /huiFu/page} 出参扁平键</li>
 *   <li>{@code commit_info}(Hutool 序列化) 与 {@code purse_ext} 的存储边界</li>
 * </ul>
 *
 * @author KC
 */
@DisplayName("汇付开户影像资料契约")
class HuiFuPurseExtContractTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private static final String FLAT_PHOTO_JSON = """
            {
              "huifuId": "6666000000000001",
              "licensePhotoUrl": "https://cdn/ent/license.jpg",
              "accountCertFrontUrl": "https://cdn/ent/account-front.jpg",
              "accountCertBackUrl": "https://cdn/ent/account-back.jpg",
              "legalCertFrontUrl": "https://cdn/ent/legal-front.jpg",
              "legalCertBackUrl": "https://cdn/ent/legal-back.jpg",
              "accountReq": {"entName": "某企业", "legalCertNo": "110101199001010011"},
              "cardReq": {"cardNo": "6222020000000000"}
            }
            """;

    @Test
    @DisplayName("入参: 照片走顶层扁平键, 无需 purseExt 嵌套")
    void deserialize_shouldBindFlatPhotoKeys() throws Exception {
        HuiFuEntUserApplyAccountReq req = mapper.readValue(FLAT_PHOTO_JSON, HuiFuEntUserApplyAccountReq.class);

        PurseExt purseExt = req.getPurseExt();
        assertNotNull(purseExt, "扁平照片键应装配进 purseExt");
        assertEquals("https://cdn/ent/license.jpg", purseExt.getLicensePhotoUrl());
        assertEquals("https://cdn/ent/account-front.jpg", purseExt.getAccountCertFrontUrl());
        assertEquals("https://cdn/ent/account-back.jpg", purseExt.getAccountCertBackUrl());
        assertEquals("https://cdn/ent/legal-front.jpg", purseExt.getLegalCertFrontUrl());
        assertEquals("https://cdn/ent/legal-back.jpg", purseExt.getLegalCertBackUrl());
        assertEquals("6666000000000001", req.getHuifuId(), "顶层 huifuId 不被照片字段顶掉");
    }

    @Test
    @DisplayName("出参: 详情/分页行平铺 5 个照片地址, 不出现 purseExt 对象")
    void serialize_shouldFlattenPhotosToRoot() throws Exception {
        PurseExt purseExt = new PurseExt();
        purseExt.setLicensePhotoUrl("https://cdn/ent/license.jpg");
        purseExt.setLegalCertFrontUrl("https://cdn/ent/legal-front.jpg");

        AccountTripartitePurseVO vo = new AccountTripartitePurseVO();
        vo.setPurseExt(purseExt);

        JsonNode node = mapper.readTree(mapper.writeValueAsString(vo));
        assertEquals("https://cdn/ent/license.jpg", node.get("licensePhotoUrl").asText());
        assertEquals("https://cdn/ent/legal-front.jpg", node.get("legalCertFrontUrl").asText());
        assertFalse(node.has("purseExt"), "出参不应出现 purseExt 嵌套对象");
    }

    @Test
    @DisplayName("存储: commit_info 走 Hutool 序列化, 与 Jackson 平展互不干扰")
    void commitInfo_hutoolKeepsNestedObject() throws Exception {
        HuiFuEntUserApplyAccountReq req = mapper.readValue(FLAT_PHOTO_JSON, HuiFuEntUserApplyAccountReq.class);

        cn.hutool.json.JSONObject stored = JSONUtil.parseObj(JSONUtil.toJsonStr(req));
        assertEquals("https://cdn/ent/license.jpg",
                stored.getJSONObject("purseExt").getStr("licensePhotoUrl"),
                "Hutool 不认 @JsonUnwrapped, 影像成组挂在 purseExt 下");
        assertFalse(stored.containsKey("licensePhotoUrl"), "Hutool 侧不做平展, 顶层不该出现照片键");
    }
}
