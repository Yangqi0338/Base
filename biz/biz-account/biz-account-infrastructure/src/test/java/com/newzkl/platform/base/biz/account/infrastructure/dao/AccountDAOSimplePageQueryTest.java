package com.newzkl.platform.base.biz.account.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.account.infrastructure.entity.AccountDO;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * 简易账号分页查询条件测试
 */
class AccountDAOSimplePageQueryTest {

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, "test"), AccountDO.class);
    }

    @Test
    void simplePageFiltersByNicknameIdentityAccountAndClient() {
        AccountQuery query = new AccountQuery();
        query.setNickname("渠道");
        query.setIdentity(AccountEnum.Identity.CHANNEL);
        query.setIdList(List.of(1001L));
        query.setClient(AccountEnum.Client.ADMIN);

        BaseLambdaQueryWrapper<AccountDO> wrapper = mock(AccountDAO.class, CALLS_REAL_METHODS).getLw(query);
        String sql = wrapper.getSqlSegment().toLowerCase(Locale.ROOT);

        assertTrue(sql.contains("nickname like"), "应按昵称模糊匹配，实际: " + sql);
        assertTrue(sql.contains("find_in_set") && sql.contains("identity_list"),
                "identity 应匹配多身份账号，实际: " + sql);
        assertTrue(sql.contains("id ="), "应限制账号 ID，实际: " + sql);
        assertTrue(sql.contains("client ="), "应限制登录端，实际: " + sql);
        assertTrue(wrapper.getParamNameValuePairs().containsValue("%渠道%"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("1002"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(1001L));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(AccountEnum.Client.ADMIN));
    }
}
