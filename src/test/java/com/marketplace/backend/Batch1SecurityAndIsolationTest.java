package com.marketplace.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class Batch1SecurityAndIsolationTest {

    private MarketplaceBackendApplication.UserRepository userRepository;
    private MaterialRequestRepository materialRequestRepository;
    private MaterialOrderRepository materialOrderRepository;
    private DeliveryRepository deliveryRepository;
    private DeliveryStatusHistoryRepository deliveryStatusHistoryRepository;
    private ProjectRepository projectRepository;

    private MarketplaceBackendApplication.MarketplaceUser buyerA;
    private MarketplaceBackendApplication.MarketplaceUser buyerB;
    private MarketplaceBackendApplication.MarketplaceUser sellerA;
    private MarketplaceBackendApplication.MarketplaceUser sellerB;

    private Authentication authBuyerA;
    private Authentication authBuyerB;
    private Authentication authSellerA;
    private Authentication authSellerB;

    private MaterialRequestController materialRequestController;
    private DirectBuyController directBuyController;
    private DeliveryService deliveryService;
    private DeliveryController deliveryController;
    private MaterialOrderService materialOrderService;
    private ProjectController projectController;

    @BeforeEach
    void setUp() {
        userRepository = mock(MarketplaceBackendApplication.UserRepository.class);
        materialRequestRepository = mock(MaterialRequestRepository.class);
        materialOrderRepository = mock(MaterialOrderRepository.class);
        deliveryRepository = mock(DeliveryRepository.class);
        deliveryStatusHistoryRepository = mock(DeliveryStatusHistoryRepository.class);
        projectRepository = mock(ProjectRepository.class);

        buyerA = makeUser(10L, "buyerA@test.com", MarketplaceBackendApplication.Role.CUSTOMER);
        buyerB = makeUser(11L, "buyerB@test.com", MarketplaceBackendApplication.Role.CUSTOMER);
        sellerA = makeUser(20L, "sellerA@test.com", MarketplaceBackendApplication.Role.MATERIAL_SELLER);
        sellerB = makeUser(21L, "sellerB@test.com", MarketplaceBackendApplication.Role.MATERIAL_SELLER);

        authBuyerA = authOf(buyerA);
        authBuyerB = authOf(buyerB);
        authSellerA = authOf(sellerA);
        authSellerB = authOf(sellerB);

        for (MarketplaceBackendApplication.MarketplaceUser u : List.of(buyerA, buyerB, sellerA, sellerB)) {
            when(userRepository.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
            when(userRepository.findByUsername(u.getEmail())).thenReturn(Optional.of(u));
            when(userRepository.findById(u.getId())).thenReturn(Optional.of(u));
        }

        materialOrderService = new MaterialOrderService(
                materialOrderRepository,
                mock(MaterialOrderItemRepository.class),
                mock(QuotationItemRepository.class),
                mock(MaterialRepository.class),
                materialRequestRepository,
                mock(QuotationRepository.class),
                mock(NotificationService.class)
        );

        deliveryService = new DeliveryService(
                deliveryRepository,
                deliveryStatusHistoryRepository,
                materialOrderRepository,
                mock(NotificationService.class)
        );
        deliveryController = new DeliveryController(deliveryService, userRepository);

        materialRequestController = new MaterialRequestController(
                materialRequestRepository,
                userRepository,
                mock(GeoLocationService.class)
        );
        ReflectionTestUtils.setField(materialRequestController, "materialOrderService", materialOrderService);

        directBuyController = new DirectBuyController(
                mock(MaterialRepository.class),
                materialRequestRepository,
                userRepository,
                mock(GeoLocationService.class),
                mock(NotificationService.class)
        );
        ReflectionTestUtils.setField(directBuyController, "materialOrderService", materialOrderService);

        projectController = new ProjectController(projectRepository, userRepository);
    }

    private MarketplaceBackendApplication.MarketplaceUser makeUser(Long id, String email, MarketplaceBackendApplication.Role role) {
        MarketplaceBackendApplication.MarketplaceUser u = new MarketplaceBackendApplication.MarketplaceUser();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail(email);
        u.setUsername(email);
        u.setName(role.name() + "_" + id);
        u.setRoles(new HashSet<>(Set.of(role)));
        u.setEnabled(true);
        return u;
    }

    private Authentication authOf(MarketplaceBackendApplication.MarketplaceUser u) {
        var authorities = u.getRoles().stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r.name()))
                .toList();
        return new UsernamePasswordAuthenticationToken(u.getEmail(), "N/A", authorities);
    }

    private MaterialRequest makeDirectRequest(Long id, String status, String verificationCode) {
        MaterialRequest mr = new MaterialRequest();
        ReflectionTestUtils.setField(mr, "id", id);
        mr.setRequestId("DMR-" + id);
        mr.setRequestType("DIRECT_MATERIAL");
        mr.setBuyer(buyerA);
        mr.setBuyerRole("CUSTOMER");
        mr.setTargetSeller(sellerA);
        mr.setStatus(status);
        mr.setVerificationCode(verificationCode);
        return mr;
    }

    private MaterialOrder makeOrder(Long id, String status, String verificationCode) {
        MaterialOrder order = new MaterialOrder();
        ReflectionTestUtils.setField(order, "id", id);
        order.setOrderCode("ORD-" + id);
        order.setBuyer(buyerA);
        order.setBuyerRole("CUSTOMER");
        order.setSeller(sellerA);
        order.setOrderStatus(status);
        order.setDeliveryStatus(status);
        order.setVerificationCode(verificationCode);
        return order;
    }

    private Delivery makeDelivery(Long id, MaterialOrder order, DeliveryStatus status, String code) {
        Delivery del = new Delivery();
        ReflectionTestUtils.setField(del, "id", id);
        del.setTrackingNumber("TRK-" + id);
        del.setMaterialOrder(order);
        del.setStatus(status);
        del.setVerificationCode(code);
        return del;
    }

    // =========================================================================
    // C1 — Material Request PATCH /{id}/status Authorization
    // =========================================================================

    @Test
    @DisplayName("C1: Non-DIRECT_MATERIAL (POSTED_REQUIREMENT) rejected with 403 for all callers")
    void c1RejectsPostedRequirementOnPatchStatus() {
        MaterialRequest req = new MaterialRequest();
        ReflectionTestUtils.setField(req, "id", 100L);
        req.setRequestType("POSTED_REQUIREMENT");
        req.setBuyer(buyerA);
        req.setStatus("NEW");
        when(materialRequestRepository.findById(100L)).thenReturn(Optional.of(req));

        ResponseEntity<?> r1 = materialRequestController.updateStatus(100L, Map.of("status", "CLOSED"), authBuyerB);
        ResponseEntity<?> r2 = materialRequestController.updateStatus(100L, Map.of("status", "CLOSED"), authSellerA);
        ResponseEntity<?> r3 = materialRequestController.updateStatus(100L, Map.of("status", "CANCELLED"), authBuyerA);

        assertEquals(HttpStatus.FORBIDDEN, r1.getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, r2.getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, r3.getStatusCode());
        verify(materialRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("C1: Unauthorized user or wrong seller rejected on DIRECT_MATERIAL PATCH status")
    void c1RejectsUnauthorizedDirectMaterialPatch() {
        MaterialRequest req = makeDirectRequest(101L, "ORDER_ACCEPTED", "BB-DM-111222");
        when(materialRequestRepository.findById(101L)).thenReturn(Optional.of(req));

        assertEquals(HttpStatus.FORBIDDEN,
                materialRequestController.updateStatus(101L, Map.of("status", "PROCESSING"), authSellerB).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN,
                materialRequestController.updateStatus(101L, Map.of("status", "PROCESSING"), authBuyerA).getStatusCode());
        verify(materialRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("C1: Assigned seller valid non-DELIVERED transition succeeds on DIRECT_MATERIAL")
    void c1AllowsValidSellerTransition() {
        MaterialRequest req = makeDirectRequest(102L, "ORDER_ACCEPTED", "BB-DM-111222");
        when(materialRequestRepository.findById(102L)).thenReturn(Optional.of(req));
        when(materialRequestRepository.save(any(MaterialRequest.class))).thenAnswer(i -> i.getArgument(0));

        ResponseEntity<?> resp = materialRequestController.updateStatus(102L, Map.of("status", "PROCESSING"), authSellerA);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("PROCESSING", req.getStatus());
    }

    // =========================================================================
    // C2 — Fail-Closed Delivery Verification Across All 4 Paths
    // =========================================================================

    @Test
    @DisplayName("C2: MaterialRequestController PATCH blocks DELIVERED and COMPLETED alias without valid code")
    void c2MaterialRequestPatchFailClosed() {
        MaterialRequest noCodeReq = makeDirectRequest(201L, "OUT_FOR_DELIVERY", null);
        when(materialRequestRepository.findById(201L)).thenReturn(Optional.of(noCodeReq));
        assertEquals(HttpStatus.CONFLICT,
                materialRequestController.updateStatus(201L, Map.of("status", "DELIVERED", "verificationCode", "BB-DM-123456"), authSellerA).getStatusCode());

        MaterialRequest codedReq = makeDirectRequest(202L, "OUT_FOR_DELIVERY", "BB-DM-654321");
        when(materialRequestRepository.findById(202L)).thenReturn(Optional.of(codedReq));
        when(materialRequestRepository.save(any(MaterialRequest.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(HttpStatus.BAD_REQUEST,
                materialRequestController.updateStatus(202L, Map.of("status", "DELIVERED"), authSellerA).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                materialRequestController.updateStatus(202L, Map.of("status", "COMPLETED", "verificationCode", "WRONG"), authSellerA).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                materialRequestController.updateStatus(202L, Map.of("status", "DELIVERED", "verificationCode", "   "), authSellerA).getStatusCode());

        assertEquals(HttpStatus.OK,
                materialRequestController.updateStatus(202L, Map.of("status", "COMPLETED", "verificationCode", "BB-DM-654321"), authSellerA).getStatusCode());
        assertEquals("DELIVERED", codedReq.getStatus());
    }

    @Test
    @DisplayName("C2: DirectBuyController unlinked fallback fails closed on missing stored, blank, or wrong code")
    void c2DirectBuyFallbackFailClosed() {
        MaterialRequest noCode = makeDirectRequest(210L, "OUT_FOR_DELIVERY", "  ");
        when(materialRequestRepository.findByIdForUpdate(210L)).thenReturn(Optional.of(noCode));
        assertEquals(HttpStatus.CONFLICT,
                directBuyController.updateDirectBuyStatus(210L, Map.of("status", "DELIVERED", "verificationCode", "BB-DM-123456"), authSellerA).getStatusCode());

        MaterialRequest coded = makeDirectRequest(211L, "OUT_FOR_DELIVERY", "BB-DM-777888");
        when(materialRequestRepository.findByIdForUpdate(211L)).thenReturn(Optional.of(coded));
        when(materialRequestRepository.save(any(MaterialRequest.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(HttpStatus.BAD_REQUEST,
                directBuyController.updateDirectBuyStatus(211L, Map.of("status", "DELIVERED"), authSellerA).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                directBuyController.updateDirectBuyStatus(211L, Map.of("status", "DELIVERED", "verificationCode", ""), authSellerA).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                directBuyController.updateDirectBuyStatus(211L, Map.of("status", "DELIVERED", "verificationCode", "BB-DM-000000"), authSellerA).getStatusCode());

        assertEquals(HttpStatus.OK,
                directBuyController.updateDirectBuyStatus(211L, Map.of("status", "DELIVERED", "verificationCode", "bb-dm-777888"), authSellerA).getStatusCode());
        assertEquals("DELIVERED", coded.getStatus());
    }

    @Test
    @DisplayName("C2: MaterialOrderService fails closed on null/blank stored code, blank submitted code, or wrong code")
    void c2MaterialOrderServiceFailClosed() {
        MaterialOrder noCodeOrder = makeOrder(220L, "OUT_FOR_DELIVERY", null);
        when(materialOrderRepository.findByIdForUpdate(220L)).thenReturn(Optional.of(noCodeOrder));
        assertThrows(IllegalStateException.class,
                () -> materialOrderService.updateOrderStatus(220L, "DELIVERED", "BB-ORD-123456", sellerA));

        MaterialOrder codedOrder = makeOrder(221L, "OUT_FOR_DELIVERY", "BB-ORD-999111");
        when(materialOrderRepository.findByIdForUpdate(221L)).thenReturn(Optional.of(codedOrder));
        when(materialOrderRepository.save(any(MaterialOrder.class))).thenAnswer(i -> i.getArgument(0));

        assertThrows(IllegalArgumentException.class,
                () -> materialOrderService.updateOrderStatus(221L, "DELIVERED", "   ", sellerA));
        assertThrows(IllegalArgumentException.class,
                () -> materialOrderService.updateOrderStatus(221L, "DELIVERED", "WRONG", sellerA));

        MaterialOrder delivered = materialOrderService.updateOrderStatus(221L, "DELIVERED", "BB-ORD-999111", sellerA);
        assertEquals("DELIVERED", delivered.getOrderStatus());
    }

    @Test
    @DisplayName("C2: DeliveryService fails closed on missing stored code, blank, or wrong code")
    void c2DeliveryServiceFailClosed() {
        MaterialOrder noCodeOrder = makeOrder(230L, "OUT_FOR_DELIVERY", null);
        Delivery noCodeDel = makeDelivery(330L, noCodeOrder, DeliveryStatus.OUT_FOR_DELIVERY, null);
        when(deliveryRepository.findByIdForUpdate(330L)).thenReturn(Optional.of(noCodeDel));
        assertThrows(IllegalStateException.class,
                () -> deliveryService.updateDeliveryStatus(330L, "DELIVERED", "BB-ORD-123456", null, null, sellerA));

        MaterialOrder codedOrder = makeOrder(231L, "OUT_FOR_DELIVERY", "BB-ORD-444555");
        Delivery codedDel = makeDelivery(331L, codedOrder, DeliveryStatus.OUT_FOR_DELIVERY, "BB-ORD-444555");
        when(deliveryRepository.findByIdForUpdate(331L)).thenReturn(Optional.of(codedDel));
        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(i -> i.getArgument(0));
        when(materialOrderRepository.save(any(MaterialOrder.class))).thenAnswer(i -> i.getArgument(0));

        assertThrows(IllegalArgumentException.class,
                () -> deliveryService.updateDeliveryStatus(331L, "DELIVERED", "", null, null, sellerA));
        assertThrows(IllegalArgumentException.class,
                () -> deliveryService.updateDeliveryStatus(331L, "DELIVERED", "WRONG", null, null, sellerA));

        Delivery done = deliveryService.updateDeliveryStatus(331L, "DELIVERED", "bb-ord-444555", null, null, sellerA);
        assertEquals(DeliveryStatus.DELIVERED, done.getStatus());
    }

    // =========================================================================
    // C3 — Verification Code Exposure (Seller Never Sees Code; Buyer Owner Does)
    // =========================================================================

    @Test
    @DisplayName("C3: DeliveryController exposes verificationCode only to actual buyer owner")
    void c3DeliveryCodeVisibility() {
        MaterialOrder order = makeOrder(300L, "OUT_FOR_DELIVERY", "BB-ORD-333222");
        Delivery del = makeDelivery(400L, order, DeliveryStatus.OUT_FOR_DELIVERY, "BB-ORD-333222");
        when(deliveryRepository.findById(400L)).thenReturn(Optional.of(del));
        when(deliveryRepository.findBySellerId(sellerA.getId())).thenReturn(List.of(del));
        when(deliveryRepository.findByBuyerId(buyerA.getId())).thenReturn(List.of(del));
        when(materialOrderRepository.findById(300L)).thenReturn(Optional.of(order));
        when(deliveryRepository.findByMaterialOrderId(300L)).thenReturn(Optional.of(del));

        // Seller list & detail & by-order omit code
        List<Map<String, Object>> sellerList = (List<Map<String, Object>>) deliveryController.getSellerDeliveries(authSellerA).getBody();
        assertNull(sellerList.get(0).get("verificationCode"));
        Map<String, Object> sellerDetail = (Map<String, Object>) deliveryController.getDeliveryById(400L, authSellerA).getBody();
        assertNull(sellerDetail.get("verificationCode"));
        Map<String, Object> sellerByOrder = (Map<String, Object>) deliveryController.getDeliveryByOrderId(300L, authSellerA).getBody();
        assertNull(sellerByOrder.get("verificationCode"));

        // Another buyer is denied (403)
        assertEquals(HttpStatus.FORBIDDEN, deliveryController.getDeliveryById(400L, authBuyerB).getStatusCode());

        // Owning buyer list & detail & by-order include exact code
        List<Map<String, Object>> buyerList = (List<Map<String, Object>>) deliveryController.getBuyerDeliveries(authBuyerA).getBody();
        assertEquals("BB-ORD-333222", buyerList.get(0).get("verificationCode"));
        Map<String, Object> buyerDetail = (Map<String, Object>) deliveryController.getDeliveryById(400L, authBuyerA).getBody();
        assertEquals("BB-ORD-333222", buyerDetail.get("verificationCode"));
        Map<String, Object> buyerByOrder = (Map<String, Object>) deliveryController.getDeliveryByOrderId(300L, authBuyerA).getBody();
        assertEquals("BB-ORD-333222", buyerByOrder.get("verificationCode"));
    }

    @Test
    @DisplayName("C3: DirectBuy accept response omits verificationCode")
    void c3DirectBuyAcceptOmitsCode() {
        MaterialRequest req = makeDirectRequest(310L, "WAITING_FOR_ACCEPTANCE", "BB-DM-888777");
        when(materialRequestRepository.findByIdForUpdate(310L)).thenReturn(Optional.of(req));
        when(materialRequestRepository.save(any(MaterialRequest.class))).thenAnswer(i -> i.getArgument(0));

        ResponseEntity<?> resp = directBuyController.acceptDirectBuyRequest(310L, authSellerA);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertNull(body.get("verificationCode"));
    }

    @Test
    @DisplayName("C3: MaterialRequestController GET /{id} omits code for seller and returns code for owning buyer")
    void c3MaterialRequestGetByIdCodeVisibility() {
        MaterialRequest req = makeDirectRequest(320L, "ACCEPTED", "BB-DM-555444");
        when(materialRequestRepository.findById(320L)).thenReturn(Optional.of(req));

        Map<?, ?> sellerView = (Map<?, ?>) materialRequestController.getMaterialRequestById("320", authSellerA).getBody();
        assertNull(sellerView.get("verificationCode"));

        Map<?, ?> buyerView = (Map<?, ?>) materialRequestController.getMaterialRequestById("320", authBuyerA).getBody();
        assertEquals("BB-DM-555444", buyerView.get("verificationCode"));

        assertEquals(HttpStatus.FORBIDDEN, materialRequestController.getMaterialRequestById("320", authBuyerB).getStatusCode());
    }

    @Test
    @DisplayName("C3: MaterialOrderService buyer card includes code, seller card omits code")
    void c3MaterialOrderCardCodeVisibility() {
        MaterialRequest mr = makeDirectRequest(330L, "ACCEPTED", "BB-DM-222333");
        when(materialOrderRepository.findByBuyerIdOrderByCreatedAtDesc(buyerA.getId())).thenReturn(List.of());
        when(materialRequestRepository.findByBuyerOrderByCreatedAtDesc(buyerA)).thenReturn(List.of(mr));
        when(materialOrderRepository.findBySellerIdOrderByCreatedAtDesc(sellerA.getId())).thenReturn(List.of());
        when(materialRequestRepository.findByTargetSellerAndRequestTypeOrderByCreatedAtDesc(sellerA, "DIRECT_MATERIAL"))
                .thenReturn(List.of(mr));

        List<Map<String, Object>> buyerOrders = materialOrderService.getAcceptedOrdersForCustomer(buyerA);
        assertEquals("BB-DM-222333", buyerOrders.get(0).get("verificationCode"));

        List<Map<String, Object>> sellerOrders = materialOrderService.getUnifiedOrdersForSeller(sellerA);
        assertNull(sellerOrders.get(0).get("verificationCode"));
    }

    // =========================================================================
    // C4 — JWT Secret Fail-Fast Validation
    // =========================================================================

    @Test
    @DisplayName("C4: JwtService rejects blank, short, and placeholder secrets when no dev/local profile")
    void c4RejectsInvalidSecretsWithoutDevProfile() {
        MockEnvironment unsetEnv = new MockEnvironment();
        assertThrows(IllegalStateException.class, () -> new MarketplaceBackendApplication.JwtService(unsetEnv, "", 86400000L));
        assertThrows(IllegalStateException.class, () -> new MarketplaceBackendApplication.JwtService(unsetEnv, "short-secret", 86400000L));
        assertThrows(IllegalStateException.class, () -> new MarketplaceBackendApplication.JwtService(unsetEnv,
                "CHANGE_THIS_TO_A_LONG_RANDOM_SECRET_KEY_AT_LEAST_32_CHARACTERS", 86400000L));

        MockEnvironment prodEnv = new MockEnvironment().withProperty("dummy", "1");
        prodEnv.setActiveProfiles("prod");
        assertThrows(IllegalStateException.class, () -> new MarketplaceBackendApplication.JwtService(prodEnv, "", 86400000L));
    }

    @Test
    @DisplayName("C4: JwtService allows ephemeral secret only in explicit dev/local profile when RENDER unset")
    void c4AllowsEphemeralOnlyInExplicitDevOrLocal() {
        MockEnvironment devEnv = new MockEnvironment();
        devEnv.setActiveProfiles("dev");
        MarketplaceBackendApplication.JwtService jwtService =
                new MarketplaceBackendApplication.JwtService(devEnv, "", 86400000L);
        assertNotNull(jwtService);

        MockEnvironment validEnv = new MockEnvironment();
        MarketplaceBackendApplication.JwtService validService =
                new MarketplaceBackendApplication.JwtService(validEnv, "a-very-strong-random-test-secret-key-at-least-32-chars", 86400000L);
        assertNotNull(validService);
    }

    // =========================================================================
    // H1 — Backend Project Ownership Isolation (Account A=2, Account B=0)
    // =========================================================================

    @Test
    @DisplayName("H1: Account A sees 2 projects, Account B sees empty [], Account B gets 403 on Account A project")
    void h1ProjectOwnershipIsolation() {
        Project p1 = new Project();
        p1.setId(1L);
        p1.setProjectId("PRJ-1");
        p1.setCustomer(buyerA);
        Project p2 = new Project();
        p2.setId(2L);
        p2.setProjectId("PRJ-2");
        p2.setCustomer(buyerA);

        when(projectRepository.findByCustomer(buyerA)).thenReturn(List.of(p1, p2));
        when(projectRepository.findByCustomer(buyerB)).thenReturn(List.of());
        when(projectRepository.findById(1L)).thenReturn(Optional.of(p1));

        List<?> aProjects = (List<?>) projectController.getCustomerProjects(authBuyerA).getBody();
        List<?> bProjects = (List<?>) projectController.getCustomerProjects(authBuyerB).getBody();
        assertEquals(2, aProjects.size());
        assertEquals(0, bProjects.size());

        assertEquals(HttpStatus.FORBIDDEN, projectController.getProjectById("1", authBuyerB).getStatusCode());
        assertEquals(HttpStatus.OK, projectController.getProjectById("1", authBuyerA).getStatusCode());
    }
}
