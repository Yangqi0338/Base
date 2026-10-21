package com.newzkl.platform.base.biz.finance.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseAlterRecordDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * 账户变动记录查询条件测试
 *
 * <p>只校验 {@code getLw} 拼出的 SQL 条件, 不连库。锁两个已确认缺陷:</p>
 * <ol>
 *   <li>{@code accountType} 曾用 {@code eq} 拼条件: 传 null 时生成 {@code account_type = null},
 *       恒不命中。平台端 {@code /purse/accountMovementDetails}、以及不传 accountType 的
 *       {@code /purse/queryAccountPurseAlterRecords} 都因此恒空;</li>
 *   <li>前端「流水号」筛选走 {@code idList}, 原 {@code getLw} 未接线, 筛选被静默忽略。</li>
 * </ol>
 *
 * @author KC
 */
@DisplayName("账户变动记录查询条件")
class AccountPurseAlterRecordDAOTest {

    /**
     * Lambda 条件需要 MP 的 TableInfo 缓存, 纯单测下手工初始化一次 (不连库)
     */
    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, AccountPurseAlterRecordDO.class);
    }

    /**
     * 只跑接口的 default 方法, 抽象 Mapper 方法由 Mockito 兜住
     */
    private AccountPurseAlterRecordDAO dao() {
        return mock(AccountPurseAlterRecordDAO.class, CALLS_REAL_METHODS);
    }

    private AccountPurseAlterRecordQuery pageQuery() {
        AccountPurseAlterRecordQuery query = new AccountPurseAlterRecordQuery();
        query.setPageNo(1);
        query.setPageSize(10);
        return query;
    }

    private String where(LambdaQueryWrapper<AccountPurseAlterRecordDO> wrapper) {
        return wrapper.getCustomSqlSegment().toLowerCase();
    }

    @Test
    @DisplayName("accountType 为 null: 不拼 account_type 条件, 避免 = null 恒不命中")
    void getLw_accountTypeNull_shouldNotEmitCondition() {
        AccountPurseAlterRecordQuery query = pageQuery();
        query.setAccountId(90001L);

        String sql = where(dao().getLw(query));

        assertTrue(sql.contains("account_id"), "应保留 account_id 条件");
        assertFalse(sql.contains("account_type"), "accountType 为空时不应拼 account_type");
    }

    @Test
    @DisplayName("accountType 有值: 正常拼 account_type 条件")
    void getLw_accountTypePresent_shouldEmitCondition() {
        AccountPurseAlterRecordQuery query = pageQuery();
        query.setAccountId(90001L);
        query.setAccountType(PurseEnum.User.SUPPLIER);

        String sql = where(dao().getLw(query));

        assertTrue(sql.contains("account_type"));
    }

    @Test
    @DisplayName("流水号 idList: 拼 id IN 条件 (原实现未接线, 筛选失效)")
    void getLw_idList_shouldEmitInCondition() {
        AccountPurseAlterRecordQuery query = pageQuery();
        query.setIdList(List.of(1L, 2L));

        String sql = where(dao().getLw(query));

        assertTrue(sql.contains("id in"), "idList 应落成 id IN 条件, 实际: " + sql);
    }

    @Test
    @DisplayName("其余筛选 (purseType / alterTypeList / earningAlterType / joinRecordKey) 均生效")
    void getLw_otherFilters_shouldEmitConditions() {
        AccountPurseAlterRecordQuery query = pageQuery();
        query.setPurseType(PurseEnum.Type.GOODS_SEAT);
        query.setAlterTypeList(List.of(PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_SUB));
        query.setEarningAlterType(com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum.PurseAlterTypeEnum.OUT);
        query.setJoinRecordKey("SPU202610200001");

        String sql = where(dao().getLw(query));

        assertTrue(sql.contains("purse_type"));
        assertTrue(sql.contains("alter_type"));
        assertTrue(sql.contains("earning_alter_type"));
        assertTrue(sql.contains("join_record_key"));
    }

    @Test
    @DisplayName("默认按主键倒序, 新流水在前")
    void getLw_shouldOrderByIdDesc() {
        String sql = where(dao().getLw(pageQuery()));

        assertTrue(sql.contains("order by") && sql.contains("id desc"), "实际: " + sql);
    }
}
