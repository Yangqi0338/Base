package com.newzkl.platform.base.common.ddd.facade;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiSpuVideoContractTest {

    @Test
    void preservesEveryVideoPathAcrossFacadeJson() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ApiSpuVO spu = mapper.readValue("{\"video\":[\"first.mp4\",\"marketing.mp4\"]}", ApiSpuVO.class);

        assertTrue(mapper.valueToTree(spu).get("video").isArray());
        assertEquals("first.mp4", mapper.valueToTree(spu).get("video").get(0).asText());
        assertEquals("marketing.mp4", mapper.valueToTree(spu).get("video").get(1).asText());
    }
}
