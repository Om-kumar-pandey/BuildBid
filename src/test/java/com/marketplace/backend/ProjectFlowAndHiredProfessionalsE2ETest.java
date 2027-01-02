package com.marketplace.backend;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end MockMvc + Spring Security + real JWT + real JPA (H2 MySQL mode) verification for:
 * 1. Post Project & Request Bid (all project types, field preservation, transaction isolation)
 * 2. Customer -> DB -> Contractor discovery -> Contractor details -> Bid -> Customer visibility
 * 3. Hired Professionals retrieval (empty, multiple, Direct Hire + Post Requirement, null safety, RBAC, isolation)
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(locations = "classpath:application.properties")
public class ProjectFlowAndHiredProfessionalsE2ETest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MarketplaceBackendApplication.UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ClientServiceRequestRepository clientServiceRequestRepository;

    @Autowired
    private ProjectProfessionalApplicationRepository applicationRepository;

    @Autowired
    private MyBidRepository myBidRepository;

    @Autowired
    private MarketplaceBackendApplication.JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    private ProjectApplicationService projectApplicationService;

    @MockitoSpyBean
    private CostEstimatorService costEstimatorService;

    private MarketplaceBackendApplication.MarketplaceUser customerA;
    private MarketplaceBackendApplication.MarketplaceUser customerB;
    private MarketplaceBackendApplication.MarketplaceUser contractor;
    private MarketplaceBackendApplication.MarketplaceUser seller;
    private MarketplaceBackendApplication.MarketplaceUser professional1;
    private MarketplaceBackendApplication.MarketplaceUser professional2;

    private String customerAToken;
    private String customerBToken;
    private String contractorToken;
    private String sellerToken;
    private String professionalToken;

    private String suffix;

    @BeforeEach
    void setUp() {
        reset(projectApplicationService, costEstimatorService);
        suffix = UUID.randomUUID().toString().substring(0, 8);

        customerA = persistUser("e2e_custa_" + suffix, "Customer A", MarketplaceBackendApplication.Role.CUSTOMER);
        customerB = persistUser("e2e_custb_" + suffix, "Customer B", MarketplaceBackendApplication.Role.CUSTOMER);
        contractor = persistUser("e2e_cont_" + suffix, "Contractor One", MarketplaceBackendApplication.Role.CONTRACTOR);
        seller = persistUser("e2e_sell_" + suffix, "Seller One", MarketplaceBackendApplication.Role.MATERIAL_SELLER);
        professional1 = persistUser("e2e_pro1_" + suffix, "Pro One", MarketplaceBackendApplication.Role.PROFESSIONAL);
        professional2 = persistUser("e2e_pro2_" + suffix, "Pro Two", MarketplaceBackendApplication.Role.PROFESSIONAL);

        customerAToken = tokenFor(customerA);
        customerBToken = tokenFor(customerB);
        contractorToken = tokenFor(contractor);
        sellerToken = tokenFor(seller);
        professionalToken = tokenFor(professional1);
    }

    @Test
    @DisplayName("1. Full Customer -> DB -> Contractor Discovery -> Details -> Bid -> Customer flow preserves every field")
    void testCompleteProjectToBidLifecycle() throws Exception {
        String customProjectId = "PRJ-E2E-" + suffix;

        Map<String, Object> floor0 = new LinkedHashMap<>();
        floor0.put("floorIndex", 0);
        floor0.put("floorNumber", "0"); // String floorNumber verifies safe parsing
        floor0.put("floorName", "Ground Floor");
        floor0.put("declaredAreaSqFt", 1200);
        floor0.put("approxArea", 1200);
        floor0.put("copyMode", "MANUAL");
        floor0.put("rooms", Map.of("Bedrooms", 2, "Bathrooms", 2, "Kitchen", 1, "Living Room", 1));
        floor0.put("roomAreas", Map.of("Bedrooms_1", 120, "Kitchen_1", 80));
        floor0.put("customDimensions", List.of(
                Map.of("roomType", "Bedrooms", "roomIndex", 1, "lengthFt", 10, "widthFt", 12, "areaSqFt", 120)
        ));
        floor0.put("specialRequirements", "Vastu east entrance");

        Map<String, Object> floor1 = new LinkedHashMap<>();
        floor1.put("floorIndex", 1);
        floor1.put("floorNumber", 1);
        floor1.put("floorName", "First Floor");
        floor1.put("declaredAreaSqFt", 1000);
        floor1.put("approxArea", 1000);
        floor1.put("copyMode", "MANUAL");
        floor1.put("sourceFloor", "0"); // String sourceFloor verifies safe parsing
        floor1.put("rooms", Map.of("Bedrooms", 3, "Bathrooms", 2, "Balcony", 1));
        floor1.put("specialRequirements", "Large front balcony");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("projectId", customProjectId);
        payload.put("projectTitle", "Modern 2-Storey Villa E2E");
        payload.put("projectType", "New Construction");
        payload.put("location", Map.of(
                "city", "Greater Noida",
                "state", "Uttar Pradesh",
                "pincode", "201310",
                "address", "Private Plot 45, Sector Alpha 2"
        ));
        payload.put("totalArea", 2200);
        payload.put("plotArea", 1800);
        payload.put("totalBuildUpAreaSqFt", 2200);
        payload.put("floors", List.of(floor0, floor1));
        payload.put("qualityTier", "Standard");
        payload.put("hasBasement", true);
        payload.put("basementAreaSqFt", 600);
        payload.put("fullBasementParking", true);
        payload.put("basementDetails", Map.of("approxArea", 600, "fullBasementParking", true, "rooms", Map.of("Parking Space", 1)));
        payload.put("scopeOfWork", List.of("Structure", "Brickwork", "Plaster", "Plumbing", "Electrical"));
        payload.put("purpose", "Self Residence");
        payload.put("plotFacing", "East");
        payload.put("cornerPlot", "Yes");
        payload.put("description", "Complete turnkey villa construction with solar wiring.");
        payload.put("paymentPreference", "Milestone Based");
        payload.put("privacyPreference", "Public to verified contractors");
        payload.put("budget", Map.of("min", 4500000, "max", 5500000));
        payload.put("timeline", Map.of("startDate", "Within 1 Month"));
        // Attempted ownership spoof MUST be ignored
        payload.put("customerId", customerB.getId());
        payload.put("estimatedCost", "1");

        MvcResult createRes = mockMvc.perform(post("/api/customer/projects/create")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(customProjectId))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();

        Map<String, Object> createBody = objectMapper.readValue(createRes.getResponse().getContentAsString(), new TypeReference<>() {});
        Long dbProjectId = ((Number) createBody.get("id")).longValue();
        assertNotEquals("1", createBody.get("estimatedCost"));

        // Verify persisted DB record and customer ownership
        Project persisted = projectRepository.findById(dbProjectId).orElseThrow();
        assertEquals(customerA.getId(), persisted.getCustomer().getId(), "Owner must come strictly from JWT");
        assertEquals("Modern 2-Storey Villa E2E", persisted.getProjectTitle());
        assertEquals("New Construction", persisted.getProjectType());
        assertEquals("Greater Noida", persisted.getCity());
        assertEquals("Uttar Pradesh", persisted.getState());
        assertEquals("201310", persisted.getPincode());
        assertEquals("Private Plot 45, Sector Alpha 2", persisted.getAddress());
        assertEquals(2200.0, persisted.getTotalArea());
        assertEquals(2200.0, persisted.getBuiltUpArea());
        assertEquals(1800.0, persisted.getPlotArea());
        assertEquals("OPEN", persisted.getStatus());
        assertEquals(4500000.0, persisted.getBudgetMin());
        assertEquals(5500000.0, persisted.getBudgetMax());
        assertEquals("Within 1 Month", persisted.getTargetStartDate());
        assertEquals("Complete turnkey villa construction with solar wiring.", persisted.getDescription());
        assertNotNull(persisted.getFloors());
        assertTrue(persisted.getFloors().contains("Ground Floor"));
        assertTrue(persisted.getFloors().contains("First Floor"));

        // Verify Customer A sees the project, Customer B cannot access it
        mockMvc.perform(get("/api/customer/projects")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.projectId == '" + customProjectId + "')].projectTitle").value("Modern 2-Storey Villa E2E"));

        mockMvc.perform(get("/api/customer/projects/" + customProjectId)
                        .header("Authorization", "Bearer " + customerBToken))
                .andExpect(status().isForbidden());

        // Verify Contractor Dashboard discovery includes the newly posted project (and hides private address)
        MvcResult contractorListRes = mockMvc.perform(get("/api/contractor/projects")
                        .header("Authorization", "Bearer " + contractorToken))
                .andExpect(status().isOk())
                .andReturn();
        String contractorListJson = contractorListRes.getResponse().getContentAsString();
        assertTrue(contractorListJson.contains(customProjectId));
        assertFalse(contractorListJson.contains("Private Plot 45, Sector Alpha 2"), "Street address must not leak to contractors");

        // Verify Contractor Project Details exposes all submitted technical specifications
        MvcResult detailRes = mockMvc.perform(get("/api/contractor/projects/" + customProjectId)
                        .header("Authorization", "Bearer " + contractorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("Modern 2-Storey Villa E2E"))
                .andExpect(jsonPath("$.projectType").value("New Construction"))
                .andExpect(jsonPath("$.location").value("Greater Noida, Uttar Pradesh 201310"))
                .andExpect(jsonPath("$.totalArea").value(2200.0))
                .andExpect(jsonPath("$.plotArea").value(1800.0))
                .andExpect(jsonPath("$.description").value("Complete turnkey villa construction with solar wiring."))
                .andExpect(jsonPath("$.qualityTier").value("Standard"))
                .andExpect(jsonPath("$.paymentPreference").value("Milestone Based"))
                .andExpect(jsonPath("$.privacyPreference").value("Public to verified contractors"))
                .andExpect(jsonPath("$.targetStartDate").value("Within 1 Month"))
                .andExpect(jsonPath("$.budgetMin").value(4500000.0))
                .andExpect(jsonPath("$.budgetMax").value(5500000.0))
                .andExpect(jsonPath("$.details.hasBasement").value(true))
                .andExpect(jsonPath("$.details.fullBasementParking").value(true))
                .andExpect(jsonPath("$.details.purpose").value("Self Residence"))
                .andExpect(jsonPath("$.details.plotFacing").value("East"))
                .andExpect(jsonPath("$.details.cornerPlot").value("Yes"))
                .andReturn();
        assertFalse(detailRes.getResponse().getContentAsString().contains("Private Plot 45, Sector Alpha 2"));

        // Non-contractor cannot access contractor project discovery
        mockMvc.perform(get("/api/contractor/projects")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isForbidden());

        // Contractor submits a bid against the newly posted project
        Map<String, Object> bidPayload = new LinkedHashMap<>();
        bidPayload.put("bidAmount", 4850000);
        bidPayload.put("materialCost", 3000000);
        bidPayload.put("labourCost", 1500000);
        bidPayload.put("otherCharges", 350000);
        bidPayload.put("estimatedDuration", "10 Months");
        bidPayload.put("scopeOfWork", "Complete turnkey execution");

        mockMvc.perform(post("/api/contractor/projects/" + customProjectId + "/bid")
                        .header("Authorization", "Bearer " + contractorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bidPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bidAmount").value(4850000.0));

        // Verify Customer A sees the submitted bid on their project
        mockMvc.perform(get("/api/customer/my-bids/projects/" + dbProjectId + "/bids")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bidAmount").value(4850000.0));
    }

    @Test
    @DisplayName("2. Notification failure MUST NOT roll back saved project or trigger HTTP 500")
    void testNotificationFailureDoesNotRollbackProject() throws Exception {
        String projectId = "PRJ-NOTIF-FAIL-" + suffix;
        doThrow(new RuntimeException("Simulated notification DB failure"))
                .when(projectApplicationService).notifyMatchingProfessionals(any(Project.class));

        Map<String, Object> payload = Map.of(
                "projectId", projectId,
                "projectTitle", "Resilient Villa",
                "projectType", "New Construction",
                "location", Map.of("city", "Lucknow", "state", "Uttar Pradesh", "pincode", "226001", "address", "Plot 9"),
                "totalArea", 1500,
                "description", "Should persist even if notification dispatch fails"
        );

        mockMvc.perform(post("/api/customer/projects/create")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(projectId))
                .andExpect(jsonPath("$.status").value("OPEN"));

        assertTrue(projectRepository.findByProjectId(projectId).isPresent(),
                "Project must remain committed even when notifyMatchingProfessionals throws");
    }

    @Test
    @DisplayName("3. Cost Estimator DB exception MUST NOT roll back saved project or trigger HTTP 500")
    void testEstimatorDbFailureDoesNotRollbackProject() throws Exception {
        String projectId = "PRJ-EST-FAIL-" + suffix;
        doThrow(new DataAccessResourceFailureException("Simulated estimator DB outage"))
                .when(costEstimatorService).calculate(any(CostEstimationRequestDto.class));

        Map<String, Object> payload = Map.of(
                "projectId", projectId,
                "projectTitle", "Estimator Resilient Project",
                "projectType", "New Construction",
                "location", Map.of("city", "Mumbai", "state", "Maharashtra", "pincode", "400001", "address", "Plot 2"),
                "totalArea", 1800,
                "estimatedCost", "1"
        );

        mockMvc.perform(post("/api/customer/projects/create")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(projectId))
                .andExpect(jsonPath("$.estimatedCost").value("Custom Evaluation Required"));

        Project saved = projectRepository.findByProjectId(projectId).orElseThrow();
        assertEquals("Custom Evaluation Required", saved.getEstimatedCost());
        assertEquals("OPEN", saved.getStatus());
    }

    @Test
    @DisplayName("4. Multiple project types (Renovation, Home Extension, Interior, Commercial, Industrial, Other) save cleanly")
    void testAllSupportedProjectTypesPersistAndDiscover() throws Exception {
        List<Map<String, Object>> cases = List.of(
                Map.of("projectId", "PRJ-REN-" + suffix, "projectTitle", "Kitchen Remodel", "projectType", "Renovation",
                        "location", Map.of("city", "Delhi", "state", "Delhi (NCT)", "pincode", "110001", "address", "A-1"),
                        "renovationAreas", List.of(Map.of("areaName", "Kitchen", "squareFootage", 180)),
                        "renovScope", List.of("Tiling", "Plumbing"), "propertyType", "Flat", "propertyAge", "12"),
                Map.of("projectId", "PRJ-EXT-" + suffix, "projectTitle", "First Floor Extension", "projectType", "Home Extension",
                        "location", Map.of("city", "Noida", "state", "Uttar Pradesh", "pincode", "201301", "address", "B-2"),
                        "extensionDetails", Map.of("type", "Vertical", "area", 900), "existingType", "Independent House"),
                Map.of("projectId", "PRJ-INT-" + suffix, "projectTitle", "3BHK Interior", "projectType", "Interior",
                        "location", Map.of("city", "Pune", "state", "Maharashtra", "pincode", "411001", "address", "C-3"),
                        "rooms", Map.of("Living Room", Map.of("scope", List.of("False Ceiling"))),
                        "scope", List.of("Woodwork"), "interiorPreferences", Map.of("theme", "Modern")),
                Map.of("projectId", "PRJ-COM-" + suffix, "projectTitle", "Retail Showroom", "projectType", "Commercial",
                        "location", Map.of("city", "Jaipur", "state", "Rajasthan", "pincode", "302001", "address", "D-4"),
                        "totalArea", 3200, "commercial", Map.of("category", "Showroom", "hvac", "Centralized AC")),
                Map.of("projectId", "PRJ-IND-" + suffix, "projectTitle", "Logistics Shed", "projectType", "Industrial",
                        "location", Map.of("city", "Surat", "state", "Gujarat", "pincode", "395001", "address", "E-5"),
                        "totalArea", 8000, "industrial", Map.of("purpose", "General Warehouse", "structuralType", "PEB")),
                Map.of("projectId", "PRJ-OTH-" + suffix, "projectTitle", "Boundary Demolition", "projectType", "Other",
                        "location", Map.of("city", "Bhopal", "state", "Madhya Pradesh", "pincode", "462001", "address", "F-6"),
                        "custom", Map.of("customCategory", "Demolition", "description", "Old wall demolition"),
                        "description", "Old wall demolition")
        );

        for (Map<String, Object> payload : cases) {
            String pid = payload.get("projectId").toString();
            mockMvc.perform(post("/api/customer/projects/create")
                            .header("Authorization", "Bearer " + customerAToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(payload)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.projectId").value(pid))
                    .andExpect(jsonPath("$.status").value("OPEN"));

            mockMvc.perform(get("/api/contractor/projects/" + pid)
                            .header("Authorization", "Bearer " + contractorToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.projectId").value(pid))
                    .andExpect(jsonPath("$.projectType").value(payload.get("projectType").toString()));
        }
    }

    @Test
    @DisplayName("5. Validation guards reject blank required fields and overlong VARCHAR(255) values with HTTP 400")
    void testProjectValidationReturns400InsteadOf500() throws Exception {
        String long260 = "A".repeat(260);

        mockMvc.perform(post("/api/customer/projects/create")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("projectTitle", "   ", "projectType", "New Construction"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/customer/projects/create")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("projectTitle", long260, "projectType", "New Construction"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/customer/projects/create")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectTitle", "Valid Title",
                                "projectType", "New Construction",
                                "location", Map.of("address", long260, "city", "Noida", "state", "Uttar Pradesh", "pincode", "201301")
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("6. Hired Professionals HTTP/JWT E2E covers empty, unified Direct Hire + Post Requirement, RBAC, and isolation")
    void testHiredProfessionalsEndToEndOverHttp() throws Exception {
        // Empty list for fresh customer
        mockMvc.perform(get("/api/hired-professionals")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        // Seed Direct Hire (Accepted + Pending) and Post Requirement (Accepted + Shortlisted) for Customer A
        ClientServiceRequest dhAccepted = new ClientServiceRequest(
                professional1, customerA, customerA.getName(), "CUSTOMER",
                "Villa Plumbing", "Plumbing", "Noida", "5 km", "2027-02-01", 15000.0, "Accepted", "Main pipeline work"
        );
        dhAccepted.setRequestId("REQ-E2E-ACC-" + suffix);
        clientServiceRequestRepository.saveAndFlush(dhAccepted);

        ClientServiceRequest dhPending = new ClientServiceRequest(
                professional2, customerA, customerA.getName(), "CUSTOMER",
                "Villa Painting", "Painting", "Noida", "5 km", "2027-02-10", 12000.0, "New", "Ignore pending"
        );
        dhPending.setRequestId("REQ-E2E-PEN-" + suffix);
        clientServiceRequestRepository.saveAndFlush(dhPending);

        Project projA = new Project();
        projA.setProjectId("PRJ-HP-" + suffix);
        projA.setProjectTitle("Alpha Tower");
        projA.setProjectType("New Construction");
        projA.setCity("Noida");
        projA.setCustomer(customerA);
        projA.setStatus("OPEN");
        projA = projectRepository.saveAndFlush(projA);

        ProjectProfessionalApplication appAccepted = new ProjectProfessionalApplication(
                projA, professional2, "Electrician", 1100.0, "PER_DAY", 2, "10 Days", "Certified wiring crew"
        );
        appAccepted.setStatus(ProjectProfessionalApplication.Status.ACCEPTED);
        appAccepted.setHiredAt(LocalDateTime.now().plusMinutes(1));
        applicationRepository.saveAndFlush(appAccepted);

        // Seed Direct Hire for Contractor and Seller
        ClientServiceRequest contHire = new ClientServiceRequest(
                professional1, contractor, contractor.getName(), "CONTRACTOR",
                "Site Audit", "Structural Engineer", "Delhi", "10 km", null, null, "Accepted", null
        );
        contHire.setRequestId("REQ-CONT-" + suffix);
        clientServiceRequestRepository.saveAndFlush(contHire);

        ClientServiceRequest sellHire = new ClientServiceRequest(
                professional2, seller, seller.getName(), "MATERIAL_SELLER",
                "Warehouse Electrical", "Electrician", "Delhi", "8 km", null, 8000.0, "Accepted", "Fix lighting"
        );
        sellHire.setRequestId("REQ-SELL-" + suffix);
        clientServiceRequestRepository.saveAndFlush(sellHire);

        // Customer A gets 2 accepted records only (no pending, no password/token leakage)
        MvcResult custARes = mockMvc.perform(get("/api/hired-professionals")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        String custAJson = custARes.getResponse().getContentAsString();
        assertTrue(custAJson.contains("DIRECT_HIRE"));
        assertTrue(custAJson.contains("POST_REQUIREMENT"));
        assertFalse(custAJson.contains("passwordHash"));
        assertFalse(custAJson.contains("REQ-E2E-PEN-"));

        // Customer B is strictly isolated (sees 0 records)
        mockMvc.perform(get("/api/hired-professionals")
                        .header("Authorization", "Bearer " + customerBToken))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        // Contractor and Material Seller see only their own records
        mockMvc.perform(get("/api/hired-professionals")
                        .header("Authorization", "Bearer " + contractorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].service").value("Structural Engineer"));

        mockMvc.perform(get("/api/hired-professionals")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].service").value("Electrician"));

        // Professional role is strictly blocked with 403
        mockMvc.perform(get("/api/hired-professionals")
                        .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().isForbidden());

        // Unauthenticated request is blocked
        mockMvc.perform(get("/api/hired-professionals"))
                .andExpect(status().is4xxClientError());
    }

    private MarketplaceBackendApplication.MarketplaceUser persistUser(
            String key,
            String name,
            MarketplaceBackendApplication.Role role
    ) {
        MarketplaceBackendApplication.MarketplaceUser u = new MarketplaceBackendApplication.MarketplaceUser();
        u.setName(name);
        u.setUsername(key);
        u.setEmail(key + "@buildbid.test");
        u.setPhone("9876543210");
        u.setLocation("Noida, UP");
        u.setPasswordHash(passwordEncoder.encode("Secret@123"));
        u.setRoles(Set.of(role));
        u.setEnabled(true);
        return userRepository.saveAndFlush(u);
    }

    private String tokenFor(MarketplaceBackendApplication.MarketplaceUser user) {
        List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r.name()))
                .toList();
        return jwtService.createToken(new User(user.getEmail(), user.getPasswordHash(), authorities));
    }
}
