package com.community.property.service;

import com.community.property.common.BusinessException;
import com.community.property.dto.RepairDtos;
import com.community.property.enums.RepairStatus;
import com.community.property.security.LoginUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("工单状态机测试")
class RepairOrderStateMachineTest {

    @Autowired
    private RepairOrderService repairOrderService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAsAdmin() {
        LoginUser admin = LoginUser.builder()
                .id(1L).username("admin").realName("系统管理员").password("x")
                .roles(List.of("ADMIN")).permissions(java.util.Set.of()).enabled(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));
    }

    private void loginAs(String username, Long id, String role, Long ownerId) {
        LoginUser user = LoginUser.builder()
                .id(id).username(username).realName(username).password("x")
                .ownerId(ownerId)
                .roles(List.of(role)).permissions(java.util.Set.of()).enabled(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    @Test
    @DisplayName("合法流转：待受理→已派单→已接单→处理中→待验收→已完成")
    void shouldTransitThroughLegalStates() {
        loginAsAdmin();
        var assigned = repairOrderService.assign(1L, new RepairDtos.AssignRequest(4L, "紧急处理"));
        assertThat(assigned.getStatus()).isEqualTo(RepairStatus.ASSIGNED.name());

        loginAs("repair01", 4L, "REPAIR", null);
        var accepted = repairOrderService.changeStatus(1L,
                new RepairDtos.StatusRequest(RepairStatus.ACCEPTED.name(), "已接单", null));
        assertThat(accepted.getStatus()).isEqualTo(RepairStatus.ACCEPTED.name());

        var processing = repairOrderService.changeStatus(1L,
                new RepairDtos.StatusRequest(RepairStatus.PROCESSING.name(), "开始处理", null));
        assertThat(processing.getStatus()).isEqualTo(RepairStatus.PROCESSING.name());

        var finished = repairOrderService.finish(1L, new RepairDtos.FinishRequest(
                new BigDecimal("80.00"), new BigDecimal("40.00"), BigDecimal.ZERO, "更换管道", "已修复", null));
        assertThat(finished.getStatus()).isEqualTo(RepairStatus.PENDING_ACCEPT.name());
        assertThat(finished.getTotalFee()).isEqualByComparingTo("120.00");
        assertThat(finished.getLogs()).isNotEmpty();
    }

    @Test
    @DisplayName("非法流转：待受理不能直接完成，必须由后端返回业务错误")
    void shouldRejectIllegalTransition() {
        loginAsAdmin();
        assertThatThrownBy(() -> repairOrderService.changeStatus(2L,
                new RepairDtos.StatusRequest(RepairStatus.COMPLETED.name(), "非法跳转", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不允许");
    }

    @Test
    @DisplayName("验收不通过后回到处理中，可再次完工")
    void shouldRejectAcceptanceAndBackToProcessing() {
        loginAsAdmin();
        // 种子数据工单 6 处于处理中且已被验收不通过
        var order = repairOrderService.detail(6L);
        assertThat(order.getStatus()).isEqualTo(RepairStatus.PROCESSING.name());
        assertThat(order.getRating()).isEqualTo(2);

        var finished = repairOrderService.finish(6L, new RepairDtos.FinishRequest(
                new BigDecimal("20.00"), new BigDecimal("30.00"), BigDecimal.ZERO, "重新更换阀芯", "二次维修完成", null));
        assertThat(finished.getStatus()).isEqualTo(RepairStatus.PENDING_ACCEPT.name());

        loginAs("owner01", 6L, "OWNER", 1L);
        var rejected = repairOrderService.accept(6L, new RepairDtos.AcceptRequest(false, 3, "仍有轻微渗水"));
        assertThat(rejected.getStatus()).isEqualTo(RepairStatus.PROCESSING.name());
    }

    @Test
    @DisplayName("维修人员不能操作非本人指派的工单")
    void shouldDenyOrderNotAssignedToWorker() {
        loginAs("repair02", 5L, "REPAIR", null);
        assertThatThrownBy(() -> repairOrderService.changeStatus(2L,
                new RepairDtos.StatusRequest(RepairStatus.ACCEPTED.name(), "越权接单", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("自己");
    }
}
