package com.newzkl.platform.base.biz.content.infrastructure.config;

import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.VideoDO;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 视频素材 AutoTable 注解契约回归
 */
class VideoMaterialSchemaTest {

    @Test
    void materialDeclaresAuditAndDescriptionMappings() throws NoSuchFieldException {
        assertThat(MaterialDO.class.getDeclaredField("description").getAnnotation(ColumnType.class).length())
                .isEqualTo(1000);
        assertThat(MaterialDO.class.getDeclaredField("auditState").getAnnotation(ColumnType.class))
                .isNotNull();
        assertThat(MaterialDO.class.getDeclaredField("auditTime")).isNotNull();
        assertThat(MaterialDO.class.getDeclaredField("lastRefuseReason")).isNotNull();
    }

    @Test
    void videoDeclaresLifecycleSnapshotsAndRelationIndex() throws NoSuchFieldException {
        assertThat(VideoDO.class.getDeclaredField("state").getAnnotation(ColumnType.class)).isNotNull();
        assertThat(VideoDO.class.getDeclaredField("supplierId")).isNotNull();
        assertThat(VideoDO.class.getDeclaredField("spuId")).isNotNull();
        TableIndexes indexes = VideoDO.class.getAnnotation(TableIndexes.class);
        assertThat(indexes.value()).extracting(TableIndex::name).contains("material_spu_state");
        assertThat(indexes.value()[0].fields()).containsExactly("materialId", "spuId", "state");
    }
}
