package com.newzkl.platform.base.common.ddd.action.config.json;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.model.annotation.JsonTranslate;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.properties.SysProperties;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.annotation.JsonClientFilter;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link JsonClientFilter} 身份过滤测试
 *
 * <p>可见性公式: 名单命中 == value 则隐藏; 无 client 视为不在名单</p>
 * <p>client 上下文经 SecurityContextHolder 造入, 每例后 remove; 静态翻译表前置空、后置还原</p>
 *
 * @author KC
 */
class JsonClientFilterSerializerTest {

    /**
     * 装 jsonTranslate + jsonClientFilter 模块的 ObjectMapper, 模拟 Boot 汇总
     */
    private ObjectMapper mapper;

    /**
     * 用例前的静态翻译表, 用于收尾还原
     */
    private Map<String, String> originTranslateMap;

    /**
     * 每例前重建 ObjectMapper 并清空静态翻译表
     */
    @BeforeEach
    void setUp() {
        JacksonConfig config = new JacksonConfig();
        mapper = new ObjectMapper().registerModules(config.jsonTranslateModule(), config.jsonClientFilterModule());
        originTranslateMap = SysProperties.translateMap;
        SysProperties.translateMap = new HashMap<>();
    }

    /**
     * 每例后还原静态翻译表并清除线程身份上下文
     */
    @AfterEach
    void tearDown() {
        SysProperties.translateMap = originTranslateMap;
        SecurityContextHolder.remove();
    }

    @Test
    @DisplayName("黑名单命中: 名单内 client 隐藏该字段")
    void blacklistHitHidden() throws Exception {
        loginAs(AccountEnum.Client.CHANNEL);
        JsonNode node = write(holder());
        assertFalse(node.has("blacklist"));
        assertTrue(node.has("plain"));
    }

    @Test
    @DisplayName("黑名单未命中: 名单外 client 照常输出")
    void blacklistMissShown() throws Exception {
        loginAs(AccountEnum.Client.ADMIN);
        assertEquals("\"成本价\"", write(holder()).get("blacklist").toString());
    }

    @Test
    @DisplayName("白名单命中: 名单内任一 client 可见")
    void whitelistHitShown() throws Exception {
        loginAs(AccountEnum.Client.PARTNER);
        assertEquals("\"内部备注\"", write(holder()).get("whitelist").toString());
    }

    @Test
    @DisplayName("白名单未命中: 名单外 client 隐藏")
    void whitelistMissHidden() throws Exception {
        loginAs(AccountEnum.Client.CHANNEL);
        assertFalse(write(holder()).has("whitelist"));
    }

    @Test
    @DisplayName("同一 mapper 对不同 client 产出不同字段集")
    void sameMapperDifferentClients() throws Exception {
        Holder holder = holder();
        loginAs(AccountEnum.Client.CHANNEL);
        assertFalse(write(holder).has("blacklist"));
        loginAs(AccountEnum.Client.ADMIN);
        assertTrue(write(holder).has("blacklist"));
    }

    @Test
    @DisplayName("无 client: 视为不在名单, 黑名单显示白名单隐藏, 不抛错")
    void noClientTreatedAsNotInList() throws Exception {
        JsonNode node = write(holder());
        assertTrue(node.has("blacklist"));
        assertFalse(node.has("whitelist"));
        assertTrue(node.has("plain"));
    }

    @Test
    @DisplayName("无请求头 client 时回落 token clientList 首值")
    void clientListFallback() throws Exception {
        SecurityContextHolder.set(TokenConstants.DETAILS_CLIENT, "channel,admin");
        JsonNode node = write(holder());
        assertFalse(node.has("blacklist"));
        assertFalse(node.has("whitelist"));
    }

    @Test
    @DisplayName("facade 上下文无 client: 与无 client 语义一致")
    void facadeContextWithoutClient() throws Exception {
        SecurityContextHolder.set(TokenConstants.FACADE, Boolean.TRUE);
        JsonNode node = write(holder());
        assertTrue(node.has("blacklist"));
        assertFalse(node.has("whitelist"));
    }

    @Test
    @DisplayName("空名单黑名单: 任何 client 都显示")
    void emptyBlacklistAlwaysShown() throws Exception {
        EmptyHolder holder = new EmptyHolder();
        holder.setEmptyBlacklist("x");
        loginAs(AccountEnum.Client.CHANNEL);
        assertTrue(write(holder).has("emptyBlacklist"));
        loginAs(AccountEnum.Client.ADMIN);
        assertTrue(write(holder).has("emptyBlacklist"));
    }

    @Test
    @DisplayName("空名单白名单: 任何 client 都隐藏")
    void emptyWhitelistAlwaysHidden() throws Exception {
        EmptyHolder holder = new EmptyHolder();
        holder.setEmptyWhitelist("x");
        loginAs(AccountEnum.Client.ADMIN);
        assertFalse(write(holder).has("emptyWhitelist"));
        loginAs(AccountEnum.Client.CHANNEL);
        assertFalse(write(holder).has("emptyWhitelist"));
    }

    @Test
    @DisplayName("组合 JsonTranslate 隐藏: 原字段与 Desc 伴生字段一并隐藏")
    void comboHiddenWithDesc() throws Exception {
        loginAs(AccountEnum.Client.CHANNEL);
        JsonNode node = write(translateHolder());
        assertFalse(node.has("combo"));
        assertFalse(node.has("comboDesc"));
    }

    @Test
    @DisplayName("组合 JsonTranslate 显示: 原字段与 Desc 伴生字段照常输出")
    void comboShownWithDesc() throws Exception {
        loginAs(AccountEnum.Client.ADMIN);
        JsonNode node = write(translateHolder());
        assertEquals("1", node.get("combo").toString());
        assertEquals("\"是\"", node.get("comboDesc").toString());
    }

    @Test
    @DisplayName("filter 模块先于 translate 注册: Desc 伴生字段仍同进同退")
    void comboHiddenWithReverseModuleOrder() throws Exception {
        JacksonConfig config = new JacksonConfig();
        ObjectMapper reverse = new ObjectMapper()
                .registerModules(config.jsonClientFilterModule(), config.jsonTranslateModule());
        loginAs(AccountEnum.Client.CHANNEL);
        JsonNode node = reverse.readTree(reverse.writeValueAsString(translateHolder()));
        assertFalse(node.has("combo"));
        assertFalse(node.has("comboDesc"));
    }

    @Test
    @DisplayName("入参反序列化不受过滤影响")
    void deserializationUnaffected() throws Exception {
        loginAs(AccountEnum.Client.CHANNEL);
        Holder parsed = mapper.readValue("{\"blacklist\":\"成本价\",\"whitelist\":\"内部备注\",\"plain\":\"公开\"}",
                Holder.class);
        assertEquals("成本价", parsed.getBlacklist());
        assertEquals("内部备注", parsed.getWhitelist());
        assertEquals("公开", parsed.getPlain());
    }

    @Test
    @DisplayName("未标注类: 输出与未注册本模块时完全一致")
    void unannotatedRegression() throws Exception {
        PlainHolder holder = new PlainHolder();
        holder.setName("公开");
        holder.setCount(3);
        loginAs(AccountEnum.Client.CHANNEL);
        assertEquals(new ObjectMapper().writeValueAsString(holder), mapper.writeValueAsString(holder));
    }

    @Test
    @DisplayName("Shape.ARRAY 隐藏: 写 null 占位, 后续元素不左移")
    void arrayShapeHiddenWritesPlaceholder() throws Exception {
        loginAs(AccountEnum.Client.CHANNEL);
        ArrayHolder holder = new ArrayHolder();
        holder.setSecret("成本价");
        holder.setName("公开");
        JsonNode node = write(holder);
        assertTrue(node.isArray());
        assertEquals(2, node.size());
        assertTrue(node.get(0).isNull());
        assertEquals("公开", node.get(1).asText());
    }

    @Test
    @DisplayName("Shape.ARRAY 可见: 按位原值输出")
    void arrayShapeVisibleKeepsValue() throws Exception {
        loginAs(AccountEnum.Client.ADMIN);
        ArrayHolder holder = new ArrayHolder();
        holder.setSecret("成本价");
        holder.setName("公开");
        JsonNode node = write(holder);
        assertEquals(2, node.size());
        assertEquals("成本价", node.get(0).asText());
        assertEquals("公开", node.get(1).asText());
    }

    @Test
    @DisplayName("组合 JsonUnwrapped 可见: 平展输出不丢失")
    void unwrappedVisibleFlattens() throws Exception {
        loginAs(AccountEnum.Client.ADMIN);
        JsonNode node = write(unwrappedHolder());
        assertFalse(node.has("ext"));
        assertEquals("X1", node.get("code").asText());
        assertTrue(node.has("name"));
    }

    @Test
    @DisplayName("组合 JsonUnwrapped 隐藏: 平展字段整组不输出")
    void unwrappedHiddenSkipsGroup() throws Exception {
        loginAs(AccountEnum.Client.CHANNEL);
        JsonNode node = write(unwrappedHolder());
        assertFalse(node.has("code"));
        assertFalse(node.has("ext"));
        assertTrue(node.has("name"));
    }

    @Test
    @DisplayName("可见且值为 null: 输出 null 不吞字段")
    void visibleNullFieldWritesNull() throws Exception {
        loginAs(AccountEnum.Client.ADMIN);
        Holder holder = new Holder();
        holder.setPlain("公开");
        JsonNode node = write(holder);
        assertTrue(node.has("blacklist"));
        assertTrue(node.get("blacklist").isNull());
        assertTrue(node.has("whitelist"));
        assertTrue(node.get("whitelist").isNull());
    }

    @Test
    @DisplayName("隐藏且值为 null: 字段仍不输出")
    void hiddenNullFieldOmitted() throws Exception {
        loginAs(AccountEnum.Client.CHANNEL);
        Holder holder = new Holder();
        holder.setPlain("公开");
        JsonNode node = write(holder);
        assertFalse(node.has("blacklist"));
        assertFalse(node.has("whitelist"));
    }

    /**
     * 造入请求头 client 身份
     *
     * @param client 客户端
     */
    private void loginAs(AccountEnum.Client client) {
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, client.getCode());
    }

    /**
     * 序列化并解析为 JSON 树
     *
     * @param value 待序列化对象
     * @return JSON 树
     * @throws Exception 序列化异常 (期望不发生)
     */
    private JsonNode write(Object value) throws Exception {
        return mapper.readTree(mapper.writeValueAsString(value));
    }

    /**
     * 构造各字段有值的过滤载体
     *
     * @return 过滤载体
     */
    private Holder holder() {
        Holder holder = new Holder();
        holder.setBlacklist("成本价");
        holder.setWhitelist("内部备注");
        holder.setPlain("公开");
        return holder;
    }

    /**
     * 构造组合注解载体
     *
     * @return 组合注解载体
     */
    private TranslateHolder translateHolder() {
        TranslateHolder holder = new TranslateHolder();
        holder.setCombo(CommonEnum.YesOrNo.YES);
        return holder;
    }

    /**
     * 构造平展组合载体
     *
     * @return 平展组合载体
     */
    private UnwrappedHolder unwrappedHolder() {
        UnwrappedHolder holder = new UnwrappedHolder();
        holder.setName("公开");
        Ext ext = new Ext();
        ext.setCode("X1");
        holder.setExt(ext);
        return holder;
    }

    /**
     * 黑/白名单与未标注字段混合载体
     *
     * <p>私有字段 + 公有 getter/setter, 对齐 lombok @Data 出参对象的注解合并路径</p>
     */
    static class Holder {
        /**
         * 黑名单: 渠道商端隐藏
         */
        @JsonClientFilter(client = {AccountEnum.Client.CHANNEL})
        private String blacklist;

        /**
         * 白名单: 仅平台端与服务商端可见
         */
        @JsonClientFilter(value = false, client = {AccountEnum.Client.ADMIN, AccountEnum.Client.PARTNER})
        private String whitelist;

        /**
         * 未标注对照字段
         */
        private String plain;

        public String getBlacklist() {
            return blacklist;
        }

        public void setBlacklist(String blacklist) {
            this.blacklist = blacklist;
        }

        public String getWhitelist() {
            return whitelist;
        }

        public void setWhitelist(String whitelist) {
            this.whitelist = whitelist;
        }

        public String getPlain() {
            return plain;
        }

        public void setPlain(String plain) {
            this.plain = plain;
        }
    }

    /**
     * 空名单边界载体
     */
    static class EmptyHolder {
        /**
         * 空名单黑名单: 对所有人显示
         */
        @JsonClientFilter(client = {})
        private String emptyBlacklist;

        /**
         * 空名单白名单: 对所有人隐藏
         */
        @JsonClientFilter(value = false, client = {})
        private String emptyWhitelist;

        public String getEmptyBlacklist() {
            return emptyBlacklist;
        }

        public void setEmptyBlacklist(String emptyBlacklist) {
            this.emptyBlacklist = emptyBlacklist;
        }

        public String getEmptyWhitelist() {
            return emptyWhitelist;
        }

        public void setEmptyWhitelist(String emptyWhitelist) {
            this.emptyWhitelist = emptyWhitelist;
        }
    }

    /**
     * 组合 {@link JsonTranslate} 载体
     */
    static class TranslateHolder {
        /**
         * 翻译 + 渠道商端隐藏
         */
        @JsonTranslate
        @JsonClientFilter(client = {AccountEnum.Client.CHANNEL})
        private CommonEnum.YesOrNo combo;

        public CommonEnum.YesOrNo getCombo() {
            return combo;
        }

        public void setCombo(CommonEnum.YesOrNo combo) {
            this.combo = combo;
        }
    }

    /**
     * 未标注回归载体
     */
    static class PlainHolder {
        /**
         * 名称
         */
        private String name;

        /**
         * 计数
         */
        private Integer count;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Integer getCount() {
            return count;
        }

        public void setCount(Integer count) {
            this.count = count;
        }
    }

    /**
     * 数组形态载体
     */
    @JsonFormat(shape = JsonFormat.Shape.ARRAY)
    @JsonPropertyOrder({"secret", "name"})
    static class ArrayHolder {
        /**
         * 渠道商端隐藏
         */
        @JsonClientFilter(client = {AccountEnum.Client.CHANNEL})
        private String secret;

        /**
         * 未标注对照字段
         */
        private String name;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    /**
     * 组合 {@link JsonUnwrapped} 载体
     */
    static class UnwrappedHolder {
        /**
         * 未标注对照字段
         */
        private String name;

        /**
         * 平展扩展组: 渠道商端整组隐藏
         */
        @JsonUnwrapped
        @JsonClientFilter(client = {AccountEnum.Client.CHANNEL})
        private Ext ext;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Ext getExt() {
            return ext;
        }

        public void setExt(Ext ext) {
            this.ext = ext;
        }
    }

    /**
     * 平展扩展字段
     */
    static class Ext {
        /**
         * 编码
         */
        private String code;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }
    }
}