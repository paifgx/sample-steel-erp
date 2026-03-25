package de.hkm.steelerp.controller;

import de.hkm.steelerp.model.ProductionOrder;
import de.hkm.steelerp.model.ProductionOrder.OrderStatus;
import de.hkm.steelerp.repository.ProductionOrderRepository;
import de.hkm.steelerp.service.ProductionReportService;
import de.hkm.steelerp.service.SapIntegrationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.bean.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration-Tests fuer den ProductionOrderController.
 *
 * Verwendet @WebMvcTest, um nur den Web-Layer zu laden.
 * Authentifizierung wird mit @WithMockUser simuliert.
 */
@WebMvcTest(ProductionOrderController.class)
class ProductionOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductionOrderRepository repository;

    @MockBean
    private SapIntegrationService sapService;

    @MockBean
    private ProductionReportService reportService;

    @Test
    @DisplayName("GET /api/v1/production-orders - alle Auftraege")
    @WithMockUser(username = "testuser")
    void getAllOrders_returnsOk() throws Exception {
        ProductionOrder order = new ProductionOrder();
        order.setId(1L);
        order.setSapOrderNumber("FA-2025-000001");
        order.setMaterialNumber("MAT-001");
        order.setSteelGrade("S355J2");
        order.setStatus(OrderStatus.GEPLANT);

        when(repository.findAll()).thenReturn(List.of(order));

        mockMvc.perform(get("/api/v1/production-orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sapOrderNumber", is("FA-2025-000001")))
                .andExpect(jsonPath("$[0].steelGrade", is("S355J2")));
    }

    @Test
    @DisplayName("GET /api/v1/production-orders/1 - einzelner Auftrag")
    @WithMockUser(username = "testuser")
    void getOrderById_returnsOrder() throws Exception {
        ProductionOrder order = new ProductionOrder();
        order.setId(1L);
        order.setSapOrderNumber("FA-2025-000042");
        order.setSteelGrade("S235JR");

        when(repository.findById(1L)).thenReturn(Optional.of(order));

        mockMvc.perform(get("/api/v1/production-orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sapOrderNumber", is("FA-2025-000042")));
    }

    @Test
    @DisplayName("GET /api/v1/production-orders/999 - nicht gefunden")
    @WithMockUser(username = "testuser")
    void getOrderById_notFound() throws Exception {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/production-orders/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/v1/production-orders - ohne Auth -> 401")
    void getOrders_unauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/production-orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST .../start - Auftrag starten")
    @WithMockUser(username = "schichtleiter")
    void startProduction_changesStatus() throws Exception {
        ProductionOrder order = new ProductionOrder();
        order.setId(1L);
        order.setSapOrderNumber("FA-2025-000001");
        order.setStatus(OrderStatus.GEPLANT);

        when(repository.findById(1L)).thenReturn(Optional.of(order));
        when(repository.save(order)).thenReturn(order);

        mockMvc.perform(post("/api/v1/production-orders/1/start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("IN_PRODUKTION")));
    }
}
