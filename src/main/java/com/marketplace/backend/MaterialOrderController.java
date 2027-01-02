package com.marketplace.backend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * BUILDBID - MATERIAL ORDER CONTROLLER (Phase 4A)
 * 
 * Minimal authenticated REST endpoints for Material Orders:
 * - GET /api/material-orders/buyer: Orders belonging to authenticated buyer
 * - GET /api/material-orders/seller: Orders belonging to authenticated seller
 * - GET /api/material-orders/{id}: Order details accessible ONLY by buyer or seller
 */
@RestController
@RequestMapping("/api/material-orders")
public class MaterialOrderController {

    private final MaterialOrderService materialOrderService;
    private final MarketplaceBackendApplication.UserRepository userRepository;
    private DirectBuyController directBuyController;

    @Autowired
    public MaterialOrderController(
            MaterialOrderService materialOrderService,
            MarketplaceBackendApplication.UserRepository userRepository
    ) {
        this.materialOrderService = materialOrderService;
        this.userRepository = userRepository;
    }

    @Autowired(required = false)
    public void setDirectBuyController(DirectBuyController directBuyController) {
        this.directBuyController = directBuyController;
    }

    /**
     * Dedicated Customer My Orders endpoint:
     * GET /api/material-orders/customer
     * GET /api/material-orders/customer-orders
     *
     * Security & Business Rules:
     * 1. JWT authentication required (401 if unauthenticated)
     * 2. CUSTOMER role required (403 if user lacks CUSTOMER role)
     * 3. Current authenticated user identity strictly from JWT context (never frontend parameter)
     * 4. Returns ONLY accepted orders (strictly excludes WAITING_FOR_ACCEPTANCE, CANCELLED, etc.)
     * 5. User data isolation: Customer A sees ONLY Customer A's accepted orders; Customer B cannot see Customer A's orders.
     */
    @GetMapping({"/customer", "/customer-orders", "/contractor", "/contractor-orders", "/professional", "/professional-orders"})
    public ResponseEntity<?> getCustomerMyOrders(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized. Please log in to view orders."));
        }

        MarketplaceBackendApplication.MarketplaceUser user = resolveUser(authentication.getName());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "User account not found. Please log in again."));
        }

        // Verify authenticated account has allowed Customer, Contractor, or Professional role
        if (!isAllowedBuyer(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only Customer, Contractor, and Professional accounts can access My Orders."));
        }

        List<Map<String, Object>> response = materialOrderService.getAcceptedOrdersForCustomer(user);
        return ResponseEntity.ok(response);
    }

    /**
     * Returns orders belonging ONLY to the authenticated buyer.
     */
    @GetMapping("/buyer")
    public ResponseEntity<?> getBuyerOrders(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized. Please log in to view orders."));
        }

        MarketplaceBackendApplication.MarketplaceUser user = resolveUser(authentication.getName());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "User account not found. Please log in again."));
        }

        if (!isAllowedBuyer(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only Customer, Contractor, and Professional accounts can access My Orders."));
        }

        List<Map<String, Object>> response = materialOrderService.getAcceptedOrdersForCustomer(user);
        return ResponseEntity.ok(response);
    }

    /**
     * Returns orders belonging ONLY to the authenticated seller.
     */
    @GetMapping("/seller")
    public ResponseEntity<?> getSellerOrders(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized. Please log in to view orders."));
        }

        MarketplaceBackendApplication.MarketplaceUser user = resolveUser(authentication.getName());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "User account not found. Please log in again."));
        }

        if (user.getRoles() == null || !(user.getRoles().contains(MarketplaceBackendApplication.Role.MATERIAL_SELLER)
                || user.getRoles().contains(MarketplaceBackendApplication.Role.SELLER))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden: Only Material Seller accounts can view seller orders."));
        }

        List<Map<String, Object>> response = materialOrderService.getUnifiedOrdersForSeller(user);
        return ResponseEntity.ok(response);
    }

    /**
     * Returns a single order if the authenticated caller is the buyer or the seller.
     * Rejects all other callers with 403 FORBIDDEN.
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getOrderById(@PathVariable("id") Long id, Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized. Please log in to view order."));
        }

        MarketplaceBackendApplication.MarketplaceUser user = resolveUser(authentication.getName());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "User account not found. Please log in again."));
        }

        try {
            MaterialOrder order = materialOrderService.getOrderById(id, user);
            return ResponseEntity.ok(materialOrderService.toResponseMap(order));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "An error occurred while retrieving order: " + e.getMessage()));
        }
    }

    /**
     * Unified status transition endpoint (Phase 4E).
     * PUT /api/material-orders/{id}/status
     * Body: { "status": "PROCESSING" }
     */
    /**
     * Unified status transition endpoint (Phase 4E).
     * PUT /api/material-orders/{id}/status
     * Body: { "status": "PROCESSING", "verificationCode": "..." }
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, Object> body,
            Authentication authentication
    ) {
        String sourceType = body != null && body.get("sourceType") != null ? body.get("sourceType").toString().trim() : null;
        if ("DIRECT_BUY".equalsIgnoreCase(sourceType) && directBuyController != null) {
            return directBuyController.updateDirectBuyStatus(id, body, authentication);
        }
        String targetStatus = body != null && body.get("status") != null ? body.get("status").toString().trim() : null;
        String verificationCode = body != null && body.get("verificationCode") != null ? body.get("verificationCode").toString().trim() : null;
        return handleStatusTransition(id, targetStatus, verificationCode, authentication);
    }

    @PostMapping("/allocate")
    public ResponseEntity<?> allocatePurchase(
            @RequestBody Map<String, Object> payload,
            Authentication authentication
    ) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized."));
        }
        MarketplaceBackendApplication.MarketplaceUser user = resolveUser(authentication.getName());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "User not found."));
        }

        Long mrId = null;
        if (payload.get("materialRequestId") != null) {
            try {
                mrId = Long.parseLong(payload.get("materialRequestId").toString().trim());
            } catch (Exception ignored) {}
        }
        if (mrId == null && payload.get("requestId") != null) {
            try {
                mrId = Long.parseLong(payload.get("requestId").toString().trim());
            } catch (Exception ignored) {}
        }
        if (mrId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "materialRequestId is required."));
        }

        try {
            Map<String, Object> result = materialOrderService.allocatePurchase(mrId, payload, user);
            return ResponseEntity.status(HttpStatus.CREATED).body(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to allocate purchase: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}/accept")
    public ResponseEntity<?> acceptOrder(@PathVariable("id") Long id, Authentication authentication) {
        return handleStatusTransition(id, "ORDER_ACCEPTED", null, authentication);
    }

    @PutMapping("/{id}/expected-delivery")
    public ResponseEntity<?> updateExpectedDelivery(
            @PathVariable("id") Long id,
            @RequestBody Map<String, Object> body,
            Authentication authentication
    ) {
        String sourceType = body != null && body.get("sourceType") != null ? body.get("sourceType").toString().trim() : null;
        if ("DIRECT_BUY".equalsIgnoreCase(sourceType) && directBuyController != null) {
            return directBuyController.updateExpectedDelivery(id, body, authentication);
        }
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized."));
        }
        MarketplaceBackendApplication.MarketplaceUser user = resolveUser(authentication.getName());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "User not found."));
        }
        String date = body != null && body.get("expectedDeliveryDate") != null ? body.get("expectedDeliveryDate").toString().trim() : "";
        if (date.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "expectedDeliveryDate is required."));
        }
        try {
            MaterialOrder updated = materialOrderService.updateExpectedDelivery(id, date, user);
            return ResponseEntity.ok(materialOrderService.toResponseMap(updated));
        } catch (NoSuchElementException e) {
            if (directBuyController != null) {
                return directBuyController.updateExpectedDelivery(id, body, authentication);
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "An error occurred while updating delivery date: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}/process")
    public ResponseEntity<?> processOrder(@PathVariable("id") Long id, Authentication authentication) {
        return handleStatusTransition(id, "PROCESSING", null, authentication);
    }

    @PutMapping("/{id}/dispatch")
    public ResponseEntity<?> dispatchOrder(@PathVariable("id") Long id, Authentication authentication) {
        return handleStatusTransition(id, "DISPATCHED", null, authentication);
    }

    @PutMapping("/{id}/out-for-delivery")
    public ResponseEntity<?> outForDeliveryOrder(@PathVariable("id") Long id, Authentication authentication) {
        return handleStatusTransition(id, "OUT_FOR_DELIVERY", null, authentication);
    }

    @PutMapping("/{id}/delivered")
    public ResponseEntity<?> deliverOrder(
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestParam(value = "verificationCode", required = false) String codeParam,
            Authentication authentication
    ) {
        String code = body != null && body.get("verificationCode") != null
                ? body.get("verificationCode").toString().trim() : codeParam;
        return handleStatusTransition(id, "DELIVERED", code, authentication);
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<?> completeOrder(@PathVariable("id") Long id, Authentication authentication) {
        return handleStatusTransition(id, "COMPLETED", null, authentication);
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancelOrder(@PathVariable("id") Long id, Authentication authentication) {
        return handleStatusTransition(id, "CANCELLED", null, authentication);
    }

    private ResponseEntity<?> handleStatusTransition(Long id, String targetStatus, String verificationCode, Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized. Please log in to update order status."));
        }

        MarketplaceBackendApplication.MarketplaceUser user = resolveUser(authentication.getName());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "User account not found. Please log in again."));
        }

        if (targetStatus == null || targetStatus.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Target status is required."));
        }

        try {
            MaterialOrder updated = materialOrderService.updateOrderStatus(id, targetStatus, verificationCode, user);
            return ResponseEntity.ok(materialOrderService.toResponseMap(updated));
        } catch (NoSuchElementException e) {
            if (directBuyController != null) {
                Map<String, Object> fallbackBody = new HashMap<>();
                fallbackBody.put("status", targetStatus);
                if (verificationCode != null) fallbackBody.put("verificationCode", verificationCode);
                return directBuyController.updateDirectBuyStatus(id, fallbackBody, authentication);
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "An error occurred while updating order status: " + e.getMessage()));
        }
    }

    private MarketplaceBackendApplication.MarketplaceUser resolveUser(String principal) {
        return userRepository.findByEmail(principal)
                .or(() -> userRepository.findByUsername(principal))
                .orElse(null);
    }

    private boolean isAllowedBuyer(MarketplaceBackendApplication.MarketplaceUser user) {
        if (user == null || user.getRoles() == null) {
            return false;
        }
        return user.getRoles().contains(MarketplaceBackendApplication.Role.CUSTOMER) ||
               user.getRoles().contains(MarketplaceBackendApplication.Role.CONTRACTOR) ||
               user.getRoles().contains(MarketplaceBackendApplication.Role.PROFESSIONAL) ||
               user.getRoles().contains(MarketplaceBackendApplication.Role.SERVICE_PROVIDER);
    }
}
