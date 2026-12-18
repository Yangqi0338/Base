package com.newzkl.platform.base.biz.sys.domain.service.impl;

import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.biz.sys.model.dict.req.DictReq;
import com.newzkl.platform.base.biz.sys.model.dict.res.DictRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfigSource;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MemberNoConfigDomainImplTest {
    private final DictDomain dict = mock(DictDomain.class);
    private final MemberNoConfigDomainImpl domain = new MemberNoConfigDomainImpl(dict);
    private final MemberNoConfigSource source = domain;

    @Test
    void readsDisabledDefaultsWhenMissing() {
        assertFalse(source.load().getEnabled());
        assertEquals(new MemberNoConfig(), domain.get());
    }

    @Test
    void roundTripsTypedRulesThroughTheSameDictionaryKey() {
        MemberNoConfig config = new MemberNoConfig();
        config.setEnabled(true);
        config.setProbability(30);
        MemberNoConfig.Rule rule = new MemberNoConfig.Rule();
        rule.setType(MemberNoConfig.Type.CUSTOM);
        rule.setName("指定号码");
        rule.setEnabled(true);
        rule.setWeight(2);
        rule.setValues(List.of("37PN9"));
        config.setRules(List.of(rule));
        domain.save(config);
        ArgumentCaptor<DictReq> saved = ArgumentCaptor.forClass(DictReq.class);
        verify(dict).dictSave(saved.capture());
        assertEquals(DictEnum.Key.MEMBER_NO_CONFIG.getCode(), saved.getValue().getCode());
        DictRes row = new DictRes();
        row.setValue(saved.getValue().getValue());
        when(dict.dictVOByCode(saved.getValue().getCode())).thenReturn(row);
        assertEquals(config, domain.get());
        assertEquals(config, source.load());
    }

    @Test
    void rejectsInvalidDictionaryDataBeforeRefresh() {
        DictRes row = new DictRes();
        row.setValue("{\"probability\":101}");
        when(dict.dictVOByCode(DictEnum.Key.MEMBER_NO_CONFIG.getCode())).thenReturn(row);
        assertThrows(IllegalArgumentException.class, source::load);
    }

    @Test
    void shouldRejectMissingOrInvalidConfigBeforeSave() {
        MemberNoConfig invalid = new MemberNoConfig();
        invalid.setProbability(101);
        assertTrue(assertThrows(BusinessException.class, () -> domain.save(null)).equalsCode(BaseErrorCode.PARAM));
        assertTrue(assertThrows(BusinessException.class, () -> domain.save(invalid)).equalsCode(BaseErrorCode.PARAM));
        verifyNoInteractions(dict);
    }
}
