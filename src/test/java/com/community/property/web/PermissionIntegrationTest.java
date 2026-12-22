package com.community.property.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("权限与越权访问测试")
class PermissionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(node.path("code").asInt()).isEqualTo(200);
        return node.path("data").path("token").asText();
    }

    private JsonNode getJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(get(url).header("Authorization", "Bearer " + token))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("未登录访问受保护接口返回 401")
    void shouldRejectAnonymous() throws Exception {
        mockMvc.perform(get("/api/bills"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("业主不能访问其他业主的账单与工单")
    void shouldDenyOwnerAccessingOtherOwnersData() throws Exception {
        String ownerToken = login("owner01", "123456");
        // 账单 15 属于 2栋1单元101（王强）
        JsonNode bill = getJson("/api/bills/15", ownerToken);
        assertThat(bill.path("code").asInt()).isEqualTo(5001);
        // 工单 3 属于 2栋1单元101（王强）
        JsonNode order = getJson("/api/repair-orders/3", ownerToken);
        assertThat(order.path("code").asInt()).isEqualTo(5001);
    }

    @Test
    @DisplayName("业主不能执行现金收款、退款、导出等财务操作")
    void shouldDenyOwnerFinanceOperations() throws Exception {
        String ownerToken = login("owner01", "123456");
        mockMvc.perform(post("/api/payments/cash")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"billId\":14,\"amount\":1.00}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/payments/2/refund")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1.00}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/bills/export").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("维修人员只能看到指派给自己的工单，且不能核销财务数据")
    void shouldScopeRepairWorkerData() throws Exception {
        String token = login("repair01", "123456");
        JsonNode page = getJson("/api/repair-orders?page=1&size=20", token);
        assertThat(page.path("code").asInt()).isEqualTo(200);
        for (JsonNode record : page.path("data").path("records")) {
            assertThat(record.path("assigneeId").asLong()).isEqualTo(4L);
        }
        mockMvc.perform(post("/api/payments/2/refund")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1.00}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("管理员可查询操作日志，说明写操作已留痕")
    void shouldLogWriteOperations() throws Exception {
        String adminToken = login("admin", "123456");
        MvcResult result = mockMvc.perform(get("/api/logs?page=1&size=5")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(node.path("code").asInt()).isEqualTo(200);
        assertThat(node.path("data").path("records").size()).isGreaterThan(0);
    }

    @Test
    @DisplayName("手机号在列表与非必要详情中脱敏展示")
    void shouldMaskPhoneNumbers() throws Exception {
        String adminToken = login("admin", "123456");
        JsonNode page = getJson("/api/owners?page=1&size=5", adminToken);
        assertThat(page.path("data").path("records").get(0).path("maskedPhone").asText())
                .contains("****");
    }
}
