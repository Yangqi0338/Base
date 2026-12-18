package com.newzkl.platform.base.biz.supplier.action;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.supplier.action.controller.IndustryController;
import com.newzkl.platform.base.biz.supplier.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.supplier.domain.adapt.repository.IndustryRepository;
import com.newzkl.platform.base.biz.supplier.domain.adapt.repository.SupplierRepository;
import com.newzkl.platform.base.biz.supplier.domain.impl.IndustryDomainImpl;
import com.newzkl.platform.base.biz.supplier.domain.impl.SupplierDomainImpl;
import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.base.biz.supplier.model.query.SupplierQuery;
import com.newzkl.platform.base.biz.supplier.model.req.IndustryCmd;
import com.newzkl.platform.base.biz.supplier.model.vo.IndustryVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SupplierIndustryTest {
    private final IndustryRepository industries = mock(IndustryRepository.class);
    private final SupplierRepository suppliers = mock(SupplierRepository.class);
    private final IndustryController controller = new IndustryController(new IndustryDomainImpl(industries));
    private final SupplierDomainImpl domain = new SupplierDomainImpl(suppliers, mock(AccountApi.class), industries);

    @Test
    void keepsCatalogRoutes() {
        assertArrayEquals(new String[]{"/goods/catalog/industry"},
                IndustryController.class.getAnnotation(RequestMapping.class).value());
        var paths = Arrays.stream(IndustryController.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(PostMapping.class))
                .flatMap(method -> Arrays.stream(method.getAnnotation(PostMapping.class).value()))
                .collect(Collectors.toSet());
        assertEquals(Set.of("createIndustry", "updateIndustry", "deleteIndustry", "pageIndustry", "bindCategory"), paths);
    }

    @Test
    void categoryBindingIsIdempotentAndCanClearTheLastCategory() {
        var industry = industry(7L, "食品");
        industry.setCategoryIdList("12");
        when(industries.industry(7L)).thenReturn(industry);
        var cmd = new IndustryCmd.BindCategory();
        cmd.setIndustryId(7L);
        cmd.setCategoryId(2L);
        cmd.setIsBind(true);
        controller.bindCategory(cmd);
        verify(industries).industryEdit(argThat(req -> req.getId().equals(7L) && "12,2".equals(req.getCategoryIdList())));
        industry.setCategoryIdList("12,2");
        controller.bindCategory(cmd);
        verify(industries, times(1)).industryEdit(any());
        cmd.setIsBind(false);
        controller.bindCategory(cmd);
        verify(industries).industryEdit(argThat(req -> "12".equals(req.getCategoryIdList())));
        industry.setCategoryIdList("2");
        controller.bindCategory(cmd);
        verify(industries).industryEdit(argThat(req -> "".equals(req.getCategoryIdList())));
        cmd.setIndustryId(99L);
        assertThrows(BusinessException.class, () -> controller.bindCategory(cmd));
    }

    @Test
    void pageResolvesNamesOnceInSupplierOrderAndIgnoresDeletedIndustries() {
        SupplierDTO first = new SupplierDTO();
        first.setIndustryIdList("8,7,8,9");
        SupplierDTO second = new SupplierDTO();
        second.setIndustryIdList("7");
        SupplierQuery query = new SupplierQuery();
        when(suppliers.page(query)).thenReturn(new Page<SupplierDTO>(2, 2, 5).setRecords(List.of(first, second)));
        when(industries.listByIds(List.of(8L, 7L, 9L))).thenReturn(List.of(industry(7L, "食品"), industry(8L, "服装")));
        var page = domain.supplierAuditPage(query);
        assertEquals(5, page.getTotal());
        assertEquals("服装,食品", page.getRecords().getFirst().getIndustryName());
        assertEquals("食品", page.getRecords().getLast().getIndustryName());
        assertEquals("8,7,8,9", first.getIndustryIdList());
        verify(industries).listByIds(List.of(8L, 7L, 9L));
        verifyNoMoreInteractions(industries);
    }

    @Test
    void detailUsesCurrentIndustryNamesAndSkipsEmptyLookups() {
        SupplierDTO supplier = new SupplierDTO();
        when(suppliers.getById(1L)).thenReturn(supplier);
        assertNull(domain.supplierDetail(1L).getIndustryName());
        verifyNoInteractions(industries);
        supplier.setIndustryIdList("7");
        when(industries.listByIds(List.of(7L))).thenReturn(List.of(industry(7L, "食品")));
        assertEquals("食品", domain.supplierDetail(1L).getIndustryName());
        assertEquals("食品", domain.supplierAuditDetail(1L).getIndustryName());
    }

    private IndustryVO industry(Long id, String name) {
        IndustryVO result = new IndustryVO();
        result.setId(id);
        result.setName(name);
        return result;
    }
}
