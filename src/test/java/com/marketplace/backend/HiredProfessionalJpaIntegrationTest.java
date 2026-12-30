package com.marketplace.backend;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BUILDBID — REAL JPA / H2 (MODE=MySQL) INTEGRATION TEST FOR HIRED PROFESSIONALS
 *
 * Unlike mocked-repository unit tests, this suite executes the real Hibernate 6
 * targeted JPQL projection queries, FK joins, null handling, enum filters,
 * role checks, ownership isolation, and Jackson DTO serialization against H2
 * running in MySQL compatibility mode.
 */
@SpringBootTest
@TestPropertySource(locations = "classpath:application.properties")
@Transactional
public class HiredProfessionalJpaIntegrationTest {

    @Autowired
    private HiredProfessionalController hiredProfessionalController;

    @Autowired
    private MarketplaceBackendApplication.UserRepository userRepository;

    @Autowired
    private ClientServiceRequestRepository clientServiceRequestRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectProfessionalApplicationRepository applicationRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private MarketplaceBackendApplication.MarketplaceUser customerA;
    private MarketplaceBackendApplication.MarketplaceUser customerB;
    private MarketplaceBackendApplication.MarketplaceUser contractor;
    private MarketplaceBackendApplication.MarketplaceUser seller;
    private MarketplaceBackendApplication.MarketplaceUser professional1;
    private MarketplaceBackendApplication.MarketplaceUser professional2;

    private String uniqueSuffix;

    @BeforeEach
    void setUp() {
        uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        customerA = persistUser("custA_" + uniqueSuffix, "Customer Alpha", MarketplaceBackendApplication.Role.CUSTOMER);
        customerB = persistUser("custB_" + uniqueSuffix, "Customer Beta", MarketplaceBackendApplication.Role.CUSTOMER);
        contractor = persistUser("cont_" + uniqueSuffix, "Contractor One", MarketplaceBackendApplication.Role.CONTRACTOR);
        seller = persistUser("sell_" + uniqueSuffix, "Seller One", MarketplaceBackendApplication.Role.MATERIAL_SELLER);
        professional1 = persistUser("pro1_" + uniqueSuffix, "Ramesh Kumar", MarketplaceBackendApplication.Role.PROFESSIONAL);
        professional2 = persistUser("pro2_" + uniqueSuffix, "Suresh Sharma", MarketplaceBackendApplication.Role.PROFESSIONAL);
    }

    @Test
    @DisplayName("1. Empty result returns HTTP 200 and empty JSON array []")
    void testEmptyResultReturns200AndEmptyArray() throws Exception {
        ResponseEntity<?> resp = hiredProfessionalController.getHiredProfessionals(authFor(customerA));
        assertEquals(HttpStatus.OK, resp.getStatusCode());

        String json = objectMapper.writeValueAsString(resp.getBody());
        assertEquals("[]", json);
    }

    @Test
    @DisplayName("2. Direct Hire accepted record loads via targeted projection and serializes cleanly")
    void testDirectHireAcceptedRecord() throws Exception {
        ClientServiceRequest accepted = createDirectHire(customerA, professional1, "Plumbing", "Accepted", 18000.0, "Fix bathroom pipe");
        createDirectHire(customerA, professional2, "Painting", "New", 12000.0, "Wall painting");
        createDirectHire(customerA, professional2, "Roofing", "Declined", 22000.0, "Terrace waterproof");
        clientServiceRequestRepository.flush();

        ResponseEntity<?> resp = hiredProfessionalController.getHiredProfessionals(authFor(customerA));
        assertEquals(HttpStatus.OK, resp.getStatusCode());

        List<Map<String, Object>> jsonList = parseJsonList(resp.getBody());
        assertEquals(1, jsonList.size());
        Map<String, Object> item = jsonList.get(0);
        assertEquals(accepted.getRequestId(), item.get("hiringId"));
        assertEquals("DIRECT_HIRE", item.get("hiredVia"));
        assertEquals("ACTIVE", item.get("status"));
        assertEquals("Plumbing", item.get("service"));
        assertEquals(18000.0, ((Number) item.get("agreedBudget")).doubleValue());
        assertEquals("Ramesh Kumar", item.get("professionalName"));
        assertFalse(item.containsKey("passwordHash"));
        assertFalse(item.containsKey("password"));
    }

    @Test
    @DisplayName("3. Post Requirement accepted application loads with project context and excludes non-accepted statuses")
    void testPostRequirementAcceptedApplication() throws Exception {
        Project project = createProject(customerA, "PRJ-INT-" + uniqueSuffix, "Greenfield Villa");
        LocalDateTime hiredTime = LocalDateTime.of(2026, 12, 15, 10, 30);

        ProjectProfessionalApplication accepted = createApplication(
                project, professional1, "Labour", 850.0, ProjectProfessionalApplication.Status.ACCEPTED, hiredTime, "Ready to start"
        );
        createApplication(project, professional2, "Electrician", 1100.0, ProjectProfessionalApplication.Status.SHORTLISTED, null, "Shortlisted");
        applicationRepository.flush();

        ResponseEntity<?> resp = hiredProfessionalController.getHiredProfessionals(authFor(customerA));
        assertEquals(HttpStatus.OK, resp.getStatusCode());

        List<Map<String, Object>> jsonList = parseJsonList(resp.getBody());
        assertEquals(1, jsonList.size());
        Map<String, Object> item = jsonList.get(0);
        assertEquals(accepted.getApplicationId(), item.get("hiringId"));
        assertEquals(project.getProjectId(), item.get("requestId"));
        assertEquals("POST_REQUIREMENT", item.get("hiredVia"));
        assertEquals("ACTIVE", item.get("status"));
        assertEquals("Labour", item.get("service"));
        assertEquals("Greenfield Villa", item.get("projectTitle"));
        assertEquals("Ready to start", ((String) item.get("projectScope")).split(" — ")[1]);
    }

    @Test
    @DisplayName("4. Multiple hired professionals across Direct Hire and Post Requirement unify and sort newest first")
    void testMultipleHiredProfessionalsUnifiedAndSorted() {
        Project project = createProject(customerA, "PRJ-MIX-" + uniqueSuffix, "Villa Expansion");
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 10, 9, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 12, 12, 9, 0);
        LocalDateTime t3 = LocalDateTime.of(2026, 12, 14, 9, 0);

        ClientServiceRequest dh = createDirectHire(customerA, professional1, "Civil Engineer", "Accepted", 45000.0, "Structural review");
        clientServiceRequestRepository.flush();
        jdbcTemplate.update("UPDATE client_service_requests SET updated_at = ? WHERE id = ?", t2, dh.getId());

        createApplication(project, professional1, "Labour", 700.0, ProjectProfessionalApplication.Status.ACCEPTED, t1, null);
        createApplication(project, professional2, "Electrician", 1200.0, ProjectProfessionalApplication.Status.ACCEPTED, t3, null);
        applicationRepository.flush();

        ResponseEntity<?> resp = hiredProfessionalController.getHiredProfessionals(authFor(customerA));
        assertEquals(HttpStatus.OK, resp.getStatusCode());

        @SuppressWarnings("unchecked")
        List<HiredProfessionalDto> list = (List<HiredProfessionalDto>) resp.getBody();
        assertNotNull(list);
        assertEquals(3, list.size());
        assertEquals("Electrician", list.get(0).getService());
        assertEquals("Civil Engineer", list.get(1).getService());
        assertEquals("Labour", list.get(2).getService());
    }

    @Test
    @DisplayName("5. Nullable optional fields in Direct Hire and Post Requirement serialize without error")
    void testNullableOptionalFieldsHandledSafely() throws Exception {
        ClientServiceRequest dh = new ClientServiceRequest();
        dh.setClient(customerA);
        dh.setProfessional(professional1);
        dh.setClientName(customerA.getName());
        dh.setProjectName("Nullable Test");
        dh.setRequestedService("Mason");
        dh.setStatus("accepted"); // lowercase status test (case-insensitive)
        dh.setClientBudget(null);
        dh.setProjectScope(null);
        dh.setLocation(null);
        dh.setDistance(null);
        dh.setTargetDate(null);
        clientServiceRequestRepository.saveAndFlush(dh);

        Project project = new Project();
        project.setProjectId("PRJ-NULL-" + uniqueSuffix);
        project.setProjectTitle("Minimal Project");
        project.setProjectType("Renovation");
        project.setCustomer(customerA);
        project.setLocation(null);
        project.setCity(null);
        project.setDescription(null);
        project = projectRepository.saveAndFlush(project);

        ProjectProfessionalApplication app = new ProjectProfessionalApplication();
        app.setProject(project);
        app.setProfessional(professional2);
        app.setTradeRole("Carpenter");
        app.setProposedRate(950.0);
        app.setRateType("PER_DAY");
        app.setStatus(ProjectProfessionalApplication.Status.ACCEPTED);
        app.setHiredAt(null);
        app.setCoverMessage(null);
        app.setEstimatedDuration(null);
        applicationRepository.saveAndFlush(app);

        ResponseEntity<?> resp = hiredProfessionalController.getHiredProfessionals(authFor(customerA));
        assertEquals(HttpStatus.OK, resp.getStatusCode());

        List<Map<String, Object>> jsonList = parseJsonList(resp.getBody());
        assertEquals(2, jsonList.size());
        assertTrue(jsonList.stream().anyMatch(m -> "Mason".equals(m.get("service")) && "".equals(m.get("projectScope"))));
        assertTrue(jsonList.stream().anyMatch(m -> "Carpenter".equals(m.get("service")) && "Project: Minimal Project".equals(m.get("projectScope"))));
    }

    @Test
    @DisplayName("6. Orphaned/missing professional_id relationship handled cleanly via LEFT JOIN (no EntityNotFoundException)")
    void testOrphanedProfessionalRelationshipDoesNotCrash() {
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY FALSE");
        try {
            jdbcTemplate.update(
                    "INSERT INTO client_service_requests " +
                    "(request_id, professional_id, client_id, client_name, project_name, requested_service, status, created_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)",
                    "REQ-ORPH-" + uniqueSuffix, 999999L, customerA.getId(), customerA.getName(),
                    "Legacy Direct Hire", "Welding", "Accepted"
            );

            Project project = createProject(customerA, "PRJ-ORPH-" + uniqueSuffix, "Orphan Test Project");
            jdbcTemplate.update(
                    "INSERT INTO project_professional_applications " +
                    "(application_id, project_id, professional_id, trade_role, proposed_rate, rate_type, status, created_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)",
                    "APP-ORPH-" + uniqueSuffix, project.getId(), 999998L, "Tiler", 600.0, "PER_DAY", "ACCEPTED"
            );
        } finally {
            jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY TRUE");
        }

        ResponseEntity<?> resp = hiredProfessionalController.getHiredProfessionals(authFor(customerA));
        assertEquals(HttpStatus.OK, resp.getStatusCode());

        @SuppressWarnings("unchecked")
        List<HiredProfessionalDto> list = (List<HiredProfessionalDto>) resp.getBody();
        assertNotNull(list);
        assertEquals(2, list.size());
        assertTrue(list.stream().anyMatch(d -> "Welding".equals(d.getService()) && d.getProfessionalUserId() == null));
        assertTrue(list.stream().anyMatch(d -> "Tiler".equals(d.getService()) && d.getProfessionalUserId() == null));
    }

    @Test
    @DisplayName("7. Invalid historical status values in client_service_requests are ignored safely")
    void testInvalidStatusValuesDoNotCrash() {
        createDirectHire(customerA, professional1, "Plumbing", "UNKNOWN_LEGACY_STATUS", 5000.0, "Legacy");
        createDirectHire(customerA, professional1, "Electrical", "Accepted", 9000.0, "Valid");
        clientServiceRequestRepository.flush();

        ResponseEntity<?> resp = hiredProfessionalController.getHiredProfessionals(authFor(customerA));
        assertEquals(HttpStatus.OK, resp.getStatusCode());

        @SuppressWarnings("unchecked")
        List<HiredProfessionalDto> list = (List<HiredProfessionalDto>) resp.getBody();
        assertEquals(1, list.size());
        assertEquals("Electrical", list.get(0).getService());
    }

    @Test
    @DisplayName("8. Cross-customer isolation strictly enforced at SQL query level")
    void testCrossCustomerIsolation() {
        Project projB = createProject(customerB, "PRJ-B-" + uniqueSuffix, "Customer B Villa");
        createDirectHire(customerB, professional1, "Architect", "Accepted", 60000.0, "Customer B only");
        createApplication(projB, professional2, "Mason", 800.0, ProjectProfessionalApplication.Status.ACCEPTED, LocalDateTime.now(), "Customer B only");
        clientServiceRequestRepository.flush();
        applicationRepository.flush();

        @SuppressWarnings("unchecked")
        List<HiredProfessionalDto> listA = (List<HiredProfessionalDto>) hiredProfessionalController.getHiredProfessionals(authFor(customerA)).getBody();
        assertNotNull(listA);
        assertTrue(listA.isEmpty(), "Customer A must not receive Customer B's hired professionals");

        @SuppressWarnings("unchecked")
        List<HiredProfessionalDto> listB = (List<HiredProfessionalDto>) hiredProfessionalController.getHiredProfessionals(authFor(customerB)).getBody();
        assertNotNull(listB);
        assertEquals(2, listB.size());
    }

    @Test
    @DisplayName("9. PROFESSIONAL role blocked with 403; unauthenticated returns 401")
    void testRoleAndAuthenticationGuards() {
        ResponseEntity<?> unauthResp = hiredProfessionalController.getHiredProfessionals(null);
        assertEquals(HttpStatus.UNAUTHORIZED, unauthResp.getStatusCode());

        ResponseEntity<?> proResp = hiredProfessionalController.getHiredProfessionals(authFor(professional1));
        assertEquals(HttpStatus.FORBIDDEN, proResp.getStatusCode());
    }

    @Test
    @DisplayName("10 & 11. CONTRACTOR and MATERIAL_SELLER can query their own accepted hired professionals")
    void testContractorAndMaterialSellerAccess() {
        createDirectHire(contractor, professional1, "Structural Engineer", "Accepted", 35000.0, "Bridge audit");
        createDirectHire(seller, professional2, "Warehouse Fabricator", "Accepted", 55000.0, "Shed truss");
        clientServiceRequestRepository.flush();

        @SuppressWarnings("unchecked")
        List<HiredProfessionalDto> contList = (List<HiredProfessionalDto>) hiredProfessionalController.getHiredProfessionals(authFor(contractor)).getBody();
        assertEquals(1, contList.size());
        assertEquals("Structural Engineer", contList.get(0).getService());

        @SuppressWarnings("unchecked")
        List<HiredProfessionalDto> sellerList = (List<HiredProfessionalDto>) hiredProfessionalController.getHiredProfessionals(authFor(seller)).getBody();
        assertEquals(1, sellerList.size());
        assertEquals("Warehouse Fabricator", sellerList.get(0).getService());
    }

    @Test
    @DisplayName("12 & 13. Dashboard stats (total, active, distinct services) match real returned backend data")
    void testDashboardStatsMatchReturnedRecords() {
        Project project = createProject(customerA, "PRJ-STAT-" + uniqueSuffix, "Stats Villa");
        createDirectHire(customerA, professional1, "Electrician", "Accepted", 10000.0, "Wiring");
        createApplication(project, professional1, "Electrician", 900.0, ProjectProfessionalApplication.Status.ACCEPTED, LocalDateTime.now(), "Extra wiring");
        createApplication(project, professional2, "Plumber", 800.0, ProjectProfessionalApplication.Status.ACCEPTED, LocalDateTime.now(), "Piping");
        clientServiceRequestRepository.flush();
        applicationRepository.flush();

        @SuppressWarnings("unchecked")
        List<HiredProfessionalDto> list = (List<HiredProfessionalDto>) hiredProfessionalController.getHiredProfessionals(authFor(customerA)).getBody();
        assertNotNull(list);

        int totalHired = list.size();
        long activeContracts = list.stream().filter(i -> "ACTIVE".equalsIgnoreCase(i.getStatus())).count();
        long distinctServices = list.stream()
                .map(i -> i.getService() != null ? i.getService().trim().toLowerCase() : "")
                .filter(s -> !s.isEmpty())
                .distinct()
                .count();

        assertEquals(3, totalHired);
        assertEquals(3, activeContracts);
        assertEquals(2, distinctServices);
    }

    // ========================================================
    // HELPERS
    // ========================================================

    private MarketplaceBackendApplication.MarketplaceUser persistUser(
            String key, String name, MarketplaceBackendApplication.Role role
    ) {
        MarketplaceBackendApplication.MarketplaceUser u = new MarketplaceBackendApplication.MarketplaceUser();
        u.setName(name);
        u.setUsername(key);
        u.setEmail(key + "@hired-test.local");
        u.setPasswordHash("$2a$10$dummyhashfordatabaseintegrationtests000000000000000");
        u.setPhone("+91 9876543210");
        u.setLocation("New Delhi");
        u.setRoles(new HashSet<>(Set.of(role)));
        u.setEnabled(true);
        return userRepository.saveAndFlush(u);
    }

    private ClientServiceRequest createDirectHire(
            MarketplaceBackendApplication.MarketplaceUser client,
            MarketplaceBackendApplication.MarketplaceUser pro,
            String service,
            String status,
            Double budget,
            String scope
    ) {
        ClientServiceRequest csr = new ClientServiceRequest();
        csr.setRequestId("REQ-" + UUID.randomUUID().toString().substring(0, 8));
        csr.setClient(client);
        csr.setProfessional(pro);
        csr.setClientName(client.getName());
        csr.setProjectName("Project " + service);
        csr.setRequestedService(service);
        csr.setStatus(status);
        csr.setClientBudget(budget);
        csr.setProjectScope(scope);
        csr.setLocation("Noida");
        return clientServiceRequestRepository.save(csr);
    }

    private Project createProject(
            MarketplaceBackendApplication.MarketplaceUser owner,
            String projectId,
            String title
    ) {
        Project p = new Project();
        p.setProjectId(projectId);
        p.setProjectTitle(title);
        p.setTitle(title);
        p.setProjectType("New Construction");
        p.setCustomer(owner);
        p.setLocation("Noida");
        p.setCity("Noida");
        return projectRepository.saveAndFlush(p);
    }

    private ProjectProfessionalApplication createApplication(
            Project project,
            MarketplaceBackendApplication.MarketplaceUser pro,
            String tradeRole,
            Double rate,
            ProjectProfessionalApplication.Status status,
            LocalDateTime hiredAt,
            String coverMessage
    ) {
        ProjectProfessionalApplication app = new ProjectProfessionalApplication();
        app.setApplicationId("APP-" + UUID.randomUUID().toString().substring(0, 8));
        app.setProject(project);
        app.setProfessional(pro);
        app.setTradeRole(tradeRole);
        app.setProposedRate(rate);
        app.setRateType("PER_DAY");
        app.setTeamSize(1);
        app.setStatus(status);
        app.setHiredAt(hiredAt);
        app.setCoverMessage(coverMessage);
        return applicationRepository.save(app);
    }

    private Authentication authFor(MarketplaceBackendApplication.MarketplaceUser user) {
        List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r.name()))
                .collect(Collectors.toList());
        return new UsernamePasswordAuthenticationToken(user.getEmail(), null, authorities);
    }

    private List<Map<String, Object>> parseJsonList(Object body) throws Exception {
        String json = objectMapper.writeValueAsString(body);
        return objectMapper.readValue(json, new TypeReference<>() {});
    }
}
