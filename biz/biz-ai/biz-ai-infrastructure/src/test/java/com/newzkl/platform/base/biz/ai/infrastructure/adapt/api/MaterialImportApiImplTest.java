package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.model.video.AiVideoMaterialImportCommand;
import com.newzkl.platform.base.biz.content.facade.MaterialFacade;
import com.newzkl.platform.base.biz.content.facade.model.MaterialAiVideoImportRpcCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MaterialImportApiImplTest {

    private final MaterialFacade materialFacade = mock(MaterialFacade.class);
    private final MaterialImportApiImpl api = new MaterialImportApiImpl();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(api, "materialFacade", materialFacade);
    }

    @Test
    void mapsImportCommandToFacade() {
        AiVideoMaterialImportCommand command = new AiVideoMaterialImportCommand();
        command.setAccountId(7L);
        command.setSpuId(9L);
        command.setTaskNo("task-1");
        command.setUrl("https://cdn/ai/video/task-1/0/video.mp4");
        command.setDurationMs(15000);

        api.importSpuVideo(command);

        ArgumentCaptor<MaterialAiVideoImportRpcCommand> rpc =
                ArgumentCaptor.forClass(MaterialAiVideoImportRpcCommand.class);
        verify(materialFacade).importAiSpuVideo(rpc.capture());
        assertThat(rpc.getValue().getAccountId()).isEqualTo(7L);
        assertThat(rpc.getValue().getSpuId()).isEqualTo(9L);
        assertThat(rpc.getValue().getTaskNo()).isEqualTo("task-1");
        assertThat(rpc.getValue().getUrl()).isEqualTo("https://cdn/ai/video/task-1/0/video.mp4");
        assertThat(rpc.getValue().getDurationMs()).isEqualTo(15000);
    }
}
