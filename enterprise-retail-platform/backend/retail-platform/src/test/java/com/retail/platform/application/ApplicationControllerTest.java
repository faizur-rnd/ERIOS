package com.retail.platform.application;

import com.retail.platform.application.ApplicationService.ClientDto;
import com.retail.platform.application.ApplicationService.ClientRegisterRequest;
import com.retail.platform.application.ApplicationService.ClientUpdateRequest;
import com.retail.platform.application.ApplicationService.ScopeDto;
import com.retail.platform.application.ApplicationService.ScopeRegisterRequest;
import com.retail.platform.application.ApplicationService.ScopeUpdateRequest;
import com.retail.platform.tenancy.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class ApplicationControllerTest {

    private static final UUID TENANT_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID CLIENT_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID SCOPE_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

    private MockMvc mockMvc;
    private ApplicationService applicationService;

    @BeforeEach
    void setContext() {
        TenantContext.setCurrentTenantId(TENANT_ID.toString());
        applicationService = mock(ApplicationService.class);
        mockMvc = standaloneSetup(new ApplicationController(applicationService)).build();
    }

    @AfterEach
    void clearContext() {
        TenantContext.clear();
    }

    @Test
    void listApplications_returnsClients() throws Exception {
        when(applicationService.listClients()).thenReturn(List.of());
        mockMvc.perform(get("/api/applications")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getApplication_returnsClient() throws Exception {
        ClientDto dto = new ClientDto();
        dto.setId(CLIENT_ID);
        dto.setClientId("web-app");
        dto.setName("Web App");
        when(applicationService.getClient(eq(CLIENT_ID))).thenReturn(java.util.Optional.of(dto));
        mockMvc.perform(get("/api/applications/{clientId}", CLIENT_ID)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.clientId").value("web-app"));
    }

    @Test
    void registerApplication_returnsClient() throws Exception {
        ClientDto dto = new ClientDto();
        dto.setId(CLIENT_ID);
        dto.setClientId("mobile-app");
        when(applicationService.registerClient(any(ClientRegisterRequest.class))).thenReturn(dto);
        mockMvc.perform(post("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"clientId\":\"mobile-app\",\"clientSecret\":\"secret\",\"name\":\"Mobile App\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.clientId").value("mobile-app"));
    }

    @Test
    void updateApplication_returnsUpdated() throws Exception {
        ClientDto dto = new ClientDto();
        dto.setId(CLIENT_ID);
        dto.setName("Updated App");
        when(applicationService.updateClient(eq(CLIENT_ID), any(ClientUpdateRequest.class))).thenReturn(dto);
        mockMvc.perform(put("/api/applications/{clientId}", CLIENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Updated App\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.name").value("Updated App"));
    }

    @Test
    void deleteApplication_returnsOk() throws Exception {
        mockMvc.perform(delete("/api/applications/{clientId}", CLIENT_ID)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk());
    }

    @Test
    void listScopes_returnsScopes() throws Exception {
        when(applicationService.listScopes()).thenReturn(List.of());
        mockMvc.perform(get("/api/applications/scopes")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getScope_returnsScope() throws Exception {
        ScopeDto dto = new ScopeDto();
        dto.setId(SCOPE_ID);
        dto.setCode("retail:read");
        dto.setName("Retail Read");
        when(applicationService.getScope(eq(SCOPE_ID))).thenReturn(java.util.Optional.of(dto));
        mockMvc.perform(get("/api/applications/scopes/{scopeId}", SCOPE_ID)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.code").value("retail:read"));
    }

    @Test
    void registerScope_returnsScope() throws Exception {
        ScopeDto dto = new ScopeDto();
        dto.setId(SCOPE_ID);
        dto.setCode("custom:scope");
        when(applicationService.registerScope(any(ScopeRegisterRequest.class))).thenReturn(dto);
        mockMvc.perform(post("/api/applications/scopes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"custom:scope\",\"name\":\"Custom Scope\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.code").value("custom:scope"));
    }

    @Test
    void deleteScope_returnsOk() throws Exception {
        mockMvc.perform(delete("/api/applications/scopes/{scopeId}", SCOPE_ID)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk());
    }
}
