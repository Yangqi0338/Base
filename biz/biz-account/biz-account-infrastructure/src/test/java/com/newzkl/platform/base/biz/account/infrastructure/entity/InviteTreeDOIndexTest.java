package com.newzkl.platform.base.biz.account.infrastructure.entity;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 邀请树模型契约测试
 *
 * <p>邀请关系闭包表以 (祖先, 后代) 与 (后代, 深度) 为业务唯一键, 防环与一人一条链
 * 依赖这两个唯一索引兜底, 这里断言字段类型与索引声明未被误改</p>
 *
 * @author noah
 */
@DisplayName("InviteTreeDO 邀请树模型")
class InviteTreeDOIndexTest {

    @Test
    @DisplayName("字段类型: 祖先/后代为 Long, 深度为 Integer, 启用为 YesOrNo")
    void shouldDeclareColumnTypes() throws NoSuchFieldException {
        assertEquals(Long.class, InviteTreeDO.class.getDeclaredField("ancestorId").getType());
        assertEquals(Long.class, InviteTreeDO.class.getDeclaredField("descendantId").getType());
        assertEquals(Integer.class, InviteTreeDO.class.getDeclaredField("depth").getType());
        assertEquals(CommonEnum.YesOrNo.class, InviteTreeDO.class.getDeclaredField("enable").getType());
    }

    @Test
    @DisplayName("唯一索引: (祖先,后代) 与 (后代,深度), 均含逻辑删除标记")
    void shouldDeclareUniqueIndexes() {
        TableIndexes indexes = InviteTreeDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes, "InviteTreeDO 必须声明 @TableIndexes");

        List<TableIndex> uniqueList = Arrays.stream(indexes.value())
                .filter(index -> IndexTypeEnum.UNIQUE == index.type())
                .toList();
        assertEquals(2, uniqueList.size(), "必须声明两个唯一索引");

        assertArrayEquals(new String[]{"ancestorId", "descendantId", "delFlag"},
                uniqueList.get(0).fields(), "唯一键必须为祖先 + 后代 + 逻辑删除标记");
        assertArrayEquals(new String[]{"descendantId", "depth", "delFlag"},
                uniqueList.get(1).fields(), "唯一键必须为后代 + 深度 + 逻辑删除标记");
    }

    @Test
    @DisplayName("普通索引: (祖先,深度) 支撑团队计数与代际查询")
    void shouldDeclareAncestorDepthIndex() {
        TableIndexes indexes = InviteTreeDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes);

        TableIndex normal = Arrays.stream(indexes.value())
                .filter(index -> IndexTypeEnum.UNIQUE != index.type())
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少 (祖先,深度) 普通索引"));

        assertArrayEquals(new String[]{"ancestorId", "depth"}, normal.fields());
    }
}
