package com.retail.platform.identity;

import com.retail.platform.common.PageResponse;
import com.retail.platform.tenancy.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class IdentityControllerTest {

    private static final UUID TENANT_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID USER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private MockMvc mockMvc;
    private IdentityService identityService;

    @BeforeEach
    void setContext() {
        TenantContext.setCurrentTenantId(TENANT_ID.toString());
        TenantContext.setCurrentUserId(USER_ID.toString());
        identityService = mock(IdentityService.class);
        mockMvc = standaloneSetup(new IdentityController(identityService))
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .build();
    }

    @AfterEach
    void clearContext() {
        TenantContext.clear();
    }

    @Test
    void resolveContext_returnsIdentityContext() throws Exception {
        IdentityService.UserContext context = new IdentityService.UserContext(
            new IdentityService.UserDto(),
            new IdentityService.TenantDto(),
            List.of("TENANT_ADMIN"),
            Set.of("tenants:read")
        );
        when(identityService.resolveContext()).thenReturn(context);

        mockMvc.perform(get("/api/identity/context")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.roles[0]").value("TENANT_ADMIN"))
            .andExpect(jsonPath("$.data.permissions[0]").value("tenants:read"));
    }

    @Test
    void listUsers_returnsPaginatedUsers() throws Exception {
        when(identityService.listUsers(any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/api/identity/users")
                .param("page", "0")
                .param("size", "20")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getUser_returnsUserWhenFound() throws Exception {
        IdentityService.UserDto user = new IdentityService.UserDto();
        user.setId(USER_ID);
        user.setEmail("user@example.com");
        when(identityService.getUser(eq(USER_ID))).thenReturn(java.util.Optional.of(user));

        mockMvc.perform(get("/api/identity/users/{userId}", USER_ID)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.email").value("user@example.com"));
    }

    @Test
    void getUser_returnsNotFoundWhenMissing() throws Exception {
        when(identityService.getUser(eq(USER_ID))).thenReturn(java.util.Optional.empty());

        mockMvc.perform(get("/api/identity/users/{userId}", USER_ID)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound());
    }

    @Test
    void updateUser_returnsUpdatedUser() throws Exception {
        IdentityService.UserDto updated = new IdentityService.UserDto();
        updated.setId(USER_ID);
        updated.setEmail("updated@example.com");
        IdentityService.UserUpdateRequest request = new IdentityService.UserUpdateRequest();
        request.setEmail("updated@example.com");
        when(identityService.updateUser(eq(USER_ID), any(IdentityService.UserUpdateRequest.class)))
            .thenReturn(updated);

        mockMvc.perform(put("/api/identity/users/{userId}", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"updated@example.com\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.email").value("updated@example.com"));
    }

    @Test
    void listRoles_returnsRoles() throws Exception {
        when(identityService.listRoles()).thenReturn(List.of());
        mockMvc.perform(get("/api/identity/roles")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void listPermissions_returnsPermissions() throws Exception {
        when(identityService.listPermissions()).thenReturn(List.of());
        mockMvc.perform(get("/api/identity/permissions")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }
}
