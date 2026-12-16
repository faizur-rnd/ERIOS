package com.retail.platform.tenancy;

import com.retail.platform.tenancy.TenantService.TenantDto;
import com.retail.platform.tenancy.TenantService.TenantCreateRequest;
import com.retail.platform.tenancy.TenantService.TenantUpdateRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class TenantControllerTest {

    private static final UUID TENANT_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    private MockMvc mockMvc;
    private TenantService tenantService;
    private TenantOnboardingService tenantOnboardingService;

    @BeforeEach
    void setContext() {
        TenantContext.setCurrentTenantId(TENANT_ID.toString());
        tenantService = mock(TenantService.class);
        tenantOnboardingService = mock(TenantOnboardingService.class);
        mockMvc = standaloneSetup(new TenantController(tenantService, tenantOnboardingService))
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .build();
    }

    @AfterEach
    void clearContext() {
        TenantContext.clear();
    }

    @Test
    void getCurrentTenant_returnsTenant() throws Exception {
        TenantDto dto = new TenantDto();
        dto.setId(TENANT_ID);
        dto.setCode("retail-corp");
        dto.setName("Retail Corp");
        when(tenantService.resolveCurrentTenant()).thenReturn(java.util.Optional.of(dto));

        mockMvc.perform(get("/api/tenants/current")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.code").value("retail-corp"));
    }

    @Test
    void getCurrentTenant_returnsNotFoundWhenAbsent() throws Exception {
        when(tenantService.resolveCurrentTenant()).thenReturn(java.util.Optional.empty());
        mockMvc.perform(get("/api/tenants/current")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound());
    }

    @Test
    void getTenant_returnsTenant() throws Exception {
        TenantDto dto = new TenantDto();
        dto.setId(TENANT_ID);
        dto.setCode("retail-corp");
        when(tenantService.getTenant(eq(TENANT_ID))).thenReturn(java.util.Optional.of(dto));
        mockMvc.perform(get("/api/tenants/{tenantId}", TENANT_ID)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.code").value("retail-corp"));
    }

    @Test
    void listTenants_returnsPaginated() throws Exception {
        when(tenantService.listTenants(any(Pageable.class))).thenReturn(Page.empty());
        mockMvc.perform(get("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void createTenant_returnsCreated() throws Exception {
        TenantDto dto = new TenantDto();
        dto.setId(TENANT_ID);
        dto.setCode("new-tenant");
        when(tenantService.createTenant(any(TenantCreateRequest.class))).thenReturn(dto);
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"new-tenant\",\"name\":\"New Tenant\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.code").value("new-tenant"));
    }

    @Test
    void updateTenant_returnsUpdated() throws Exception {
        TenantDto dto = new TenantDto();
        dto.setId(TENANT_ID);
        dto.setName("Updated Name");
        when(tenantService.updateTenant(eq(TENANT_ID), any(TenantUpdateRequest.class))).thenReturn(dto);
        mockMvc.perform(put("/api/tenants/{tenantId}", TENANT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Updated Name\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.name").value("Updated Name"));
    }

    @Test
    void updateSettings_returnsUpdated() throws Exception {
        TenantDto dto = new TenantDto();
        dto.setId(TENANT_ID);
        dto.setSettings(Map.of("theme", "dark"));
        when(tenantService.updateSettings(eq(TENANT_ID), any(Map.class))).thenReturn(dto);
        mockMvc.perform(patch("/api/tenants/{tenantId}/settings", TENANT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"settings\":{\"theme\":\"dark\"}}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.settings.theme").value("dark"));
    }

    @Test
    void updateBranding_returnsUpdated() throws Exception {
        TenantDto dto = new TenantDto();
        dto.setId(TENANT_ID);
        dto.setBranding(Map.of("logo", "/logo.png"));
        when(tenantService.updateBranding(eq(TENANT_ID), any(Map.class))).thenReturn(dto);
        mockMvc.perform(patch("/api/tenants/{tenantId}/branding", TENANT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"branding\":{\"logo\":\"/logo.png\"}}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.branding.logo").value("/logo.png"));
    }
}
