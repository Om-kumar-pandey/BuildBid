/**
 * Contractor Dashboard - Dynamic Engine
 * Connects directly to authoritative backend projects API
 */

function getApiBaseUrl() {
  if (typeof window !== "undefined" && window.location) {
    if (window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1") {
      return "http://localhost:8080";
    }
  }
  return "https://buildbid-ap3j.onrender.com";
}

const API_BASE_URL = getApiBaseUrl();

function getCleanToken() {
  let token = localStorage.getItem("token") ||
              localStorage.getItem("authToken") ||
              localStorage.getItem("marketplaceToken") ||
              sessionStorage.getItem("token") || "";
  if (!token) return "";
  token = String(token).trim();
  let changed = true;
  while (changed) {
    changed = false;
    if ((token.startsWith('"') && token.endsWith('"')) || (token.startsWith("'") && token.endsWith("'"))) {
      token = token.slice(1, -1).trim();
      changed = true;
    }
    if (token.startsWith("Bearer ")) {
      token = token.substring(7).trim();
      changed = true;
    }
  }
  return token;
}

// 1. Current Logged-in Contractor Fetch
function getLoggedInContractor() {
  const rawData = localStorage.getItem("currentUser") ||
                  localStorage.getItem("loggedInUser") ||
                  sessionStorage.getItem("currentUser");

  if (!rawData) {
    alert("Please log in with a contractor account first!");
    window.location.href = "index.html";
    return null;
  }

  const user = JSON.parse(rawData);

  // Validate Contractor Role
  const rawPrimaryRole = user.role || (user.roles && user.roles[0]) || "";
  const userRole = String(typeof rawPrimaryRole === "string" ? rawPrimaryRole : rawPrimaryRole.name || rawPrimaryRole.authority || "")
    .replace("ROLE_", "")
    .trim()
    .toUpperCase();
  if (userRole && userRole !== "CONTRACTOR") {
    alert("Access Denied: This dashboard is reserved for Contractors only!");
    window.location.href = "index.html";
    return null;
  }

  return user;
}

async function verifyContractorSession() {
  const token = getCleanToken();
  if (!token) {
    window.location.href = "index.html";
    return false;
  }
  try {
    const res = await fetch(`${API_BASE_URL}/api/me`, {
      method: "GET",
      headers: {
        "Authorization": `Bearer ${token}`,
        "Accept": "application/json"
      }
    });
    if (res.status === 401 || res.status === 403) {
      window.location.href = "index.html";
      return false;
    }
    if (res.ok) {
      const profile = await res.json();
      const rolesList = Array.isArray(profile.roles) ? profile.roles : [];
      const hasContractorRole = rolesList.some(r => {
        const rStr = String(typeof r === "string" ? r : r.name || r.authority || "")
          .replace("ROLE_", "")
          .trim()
          .toUpperCase();
        return rStr === "CONTRACTOR";
      });
      if (!hasContractorRole) {
        window.location.href = "index.html";
        return false;
      }
    }
    return true;
  } catch (e) {
    console.warn("Contractor session verification network warning:", e);
    return true;
  }
}

// 2. Render Profile & Dynamic Stats
function renderContractorDashboard(user) {
  if (!user) return;

  const displayName = user.name || user.companyName || user.username || "Contractor";

  // Dynamic Initials ('HK')
  const initials = displayName
    .split(" ")
    .filter(Boolean)
    .map(w => w[0])
    .slice(0, 2)
    .join("")
    .toUpperCase() || "C";

  // Top Bar Details
  const topNavName = document.getElementById("top-nav-name");
  if (topNavName) topNavName.textContent = displayName;

  const topNavBadge = document.getElementById("top-nav-badge");
  if (topNavBadge) topNavBadge.textContent = "Verified Contractor";

  const topNavAvatarText = document.getElementById("top-nav-avatar-text");
  if (topNavAvatarText) topNavAvatarText.textContent = initials;

  // Banner Details
  const bannerName = document.getElementById("banner-contractor-name");
  if (bannerName) {
    bannerName.innerHTML = `${escapeHTML(displayName)} <i class="fa-solid fa-circle-check verified-icon"></i>`;
  }

  const bannerTagline = document.getElementById("banner-contractor-tagline");
  if (bannerTagline) {
    bannerTagline.textContent = user.contractorType || user.specialization || "Civil Contractor";
  }

  const bannerLocation = document.getElementById("banner-location");
  if (bannerLocation) {
    bannerLocation.textContent = user.location || user.city || "Greater Noida, UP";
  }

  const bannerPhone = document.getElementById("banner-phone");
  if (bannerPhone) {
    bannerPhone.textContent = user.phone ? `+91 ${user.phone}` : "Not Provided";
  }

  const bannerEmail = document.getElementById("banner-email");
  if (bannerEmail) {
    bannerEmail.textContent = user.email || "Not Provided";
  }

  const logoText = document.getElementById("banner-logo-text");
  if (logoText) logoText.textContent = initials;

  // Profile Photo Dynamic Display
  const bannerAvatarImg = document.getElementById("banner-avatar-img");
  if (bannerAvatarImg) {
    const savedPreview = sessionStorage.getItem("contractorProfilePhotoPreview") || localStorage.getItem("contractorProfilePhotoPreview");
    const customPhoto = savedPreview || user.profilePhoto || user.avatarUrl || user.profilePhotoUrl || user.photo || user.image;
    if (customPhoto && String(customPhoto).trim() !== "") {
      bannerAvatarImg.src = String(customPhoto).trim();
    } else {
      bannerAvatarImg.src = `https://ui-avatars.com/api/?background=0D8ABC&color=fff&name=${encodeURIComponent(displayName)}`;
    }
    bannerAvatarImg.onerror = function() {
      this.onerror = null;
      this.src = "hero-building.jpg";
    };
  }

  // Real Dynamic Stats
  const stats = user.stats || {};
  const completedProjects = stats.completedProjects ?? 0;
  const totalEarnings = stats.totalEarnings ? `₹${stats.totalEarnings}` : "₹0";
  const rating = stats.rating ? stats.rating : "0.0";
  const reviewsCount = stats.reviewsCount ?? 0;
  const totalBids = stats.totalBids ?? 0;
  const activeBids = stats.activeBids ?? 0;
  const projectsWon = stats.projectsWon ?? 0;
  const responseRate = stats.responseRate || "0%";
  const onTimeDelivery = stats.onTimeDelivery || "0%";

  // Banner right-side metrics
  const bRating = document.getElementById("banner-rating");
  if (bRating) bRating.textContent = rating;
  const bReviews = document.getElementById("banner-reviews-count");
  if (bReviews) bReviews.textContent = `(${reviewsCount} Reviews)`;
  const bComp = document.getElementById("banner-completed-projects");
  if (bComp) bComp.textContent = completedProjects;
  const bEarn = document.getElementById("banner-total-earnings");
  if (bEarn) bEarn.textContent = totalEarnings;

  // KPI Grid Cards
  const sTotBids = document.getElementById("stat-total-bids");
  if (sTotBids) sTotBids.textContent = totalBids;
  const sActBids = document.getElementById("stat-active-bids");
  if (sActBids) sActBids.textContent = activeBids;
  const sWon = document.getElementById("stat-projects-won");
  if (sWon) sWon.textContent = projectsWon;
  const sTotEarn = document.getElementById("stat-total-earnings");
  if (sTotEarn) sTotEarn.textContent = totalEarnings;

  // Sidebar badges are managed authoritatively by syncContractorBadges()

  // Performance Column
  const pResp = document.getElementById("perf-response-rate");
  if (pResp) pResp.textContent = responseRate;
  const pComp = document.getElementById("perf-projects-completed");
  if (pComp) pComp.textContent = completedProjects;
  const pOnTime = document.getElementById("perf-ontime-delivery");
  if (pOnTime) pOnTime.textContent = onTimeDelivery;
  const pRating = document.getElementById("perf-rating");
  if (pRating) pRating.textContent = rating === "0.0" ? "0 / 5" : `${rating} / 5`;
}

// 3. Customer Projects Feed (Authoritative Backend State)
let cachedContractorProjects = [];
let isFetchingProjects = false;

async function loadContractorProjects() {
  if (isFetchingProjects) return;
  isFetchingProjects = true;

  const container = document.getElementById("projects-list");
  const token = getCleanToken();

  if (container && (!cachedContractorProjects || cachedContractorProjects.length === 0)) {
    container.innerHTML = `
      <div style="background:#ffffff; border-radius:8px; padding: 2.5rem; text-align:center; color:#64748b;">
        <i class="fa-solid fa-spinner fa-spin" style="font-size:2rem; color:#0284c7; margin-bottom:10px;"></i>
        <p style="font-size:0.9rem; margin:0;">Loading live customer projects from database...</p>
      </div>
    `;
  }

  try {
    const response = await fetch(`${API_BASE_URL}/api/contractor/projects`, {
      method: "GET",
      headers: {
        "Content-Type": "application/json",
        "Authorization": token ? `Bearer ${token}` : ""
      }
    });

    if (response.ok) {
      const data = await response.json();
      cachedContractorProjects = Array.isArray(data) ? data : [];
    } else if (response.status === 401) {
      console.warn("Unauthorized: contractor token expired or missing.");
    } else if (response.status === 403) {
      console.warn("Forbidden: Contractor role required.");
    }
  } catch (err) {
    console.error("Error loading contractor projects:", err);
  } finally {
    isFetchingProjects = false;
    renderCustomerProjects("all");
  }
}

// ================= BUILD BID PROJECT TYPE IMAGE SYSTEM =================
const PROJECT_CATEGORY_IMAGES = {
  new_construction: "NEW CONSTRUCTION.png",
  renovation: "RENOVATION.png",
  home_extension: "HOME EXTENSION.png",
  interior_design: "INTERIOR DESIGN.png",
  commercial_construction: "COMMERCIAL CONSTRUCTION.png",
  industrial_warehouse: "INDUSTRIRAL AND WAREHOUSE.png",
  others: "OTHERS.png"
};

function getProjectCardImage(projectType) {
  const norm = String(projectType || "").trim().toLowerCase();
  if (norm.includes("new") || (norm.includes("construct") && !norm.includes("commercial") && !norm.includes("indust"))) {
    return PROJECT_CATEGORY_IMAGES.new_construction;
  }
  if (norm.includes("renov") || norm.includes("remodel")) {
    return PROJECT_CATEGORY_IMAGES.renovation;
  }
  if (norm.includes("extens")) {
    return PROJECT_CATEGORY_IMAGES.home_extension;
  }
  if (norm.includes("interior") || norm.includes("design")) {
    return PROJECT_CATEGORY_IMAGES.interior_design;
  }
  if (norm.includes("commercial") || norm.includes("showroom") || norm.includes("office") || norm.includes("retail")) {
    return PROJECT_CATEGORY_IMAGES.commercial_construction;
  }
  if (norm.includes("indust") || norm.includes("warehouse") || norm.includes("factory")) {
    return PROJECT_CATEGORY_IMAGES.industrial_warehouse;
  }
  return PROJECT_CATEGORY_IMAGES.others;
}

function renderCustomerProjects(filterType = "all") {
  const container = document.getElementById("projects-list");
  if (!container) return;

  const badgeProjects = document.getElementById("nav-badge-projects");
  if (badgeProjects) {
    badgeProjects.textContent = cachedContractorProjects.length;
    sessionStorage.setItem('contractor_badge_projects', cachedContractorProjects.length);
  }

  let projects = [...cachedContractorProjects];

  if (filterType !== "all") {
    projects = projects.filter(p => {
      const s = (p.status || "OPEN").toUpperCase();
      if (filterType === "Open for Bidding") {
        return s === "OPEN" || s === "OPEN FOR BIDDING" || s === "OPEN FOR BIDS";
      }
      return s.toLowerCase() === filterType.toLowerCase();
    });
  }

  container.innerHTML = "";

  if (projects.length === 0) {
    container.innerHTML = `
      <div style="background:#ffffff; border-radius:8px; padding: 2.5rem; text-align:center; color:#64748b;">
        <i class="fa-regular fa-folder-open" style="font-size:2.5rem; color:#94a3b8; margin-bottom:10px;"></i>
        <h4 style="color:#334155; margin-bottom:4px;">No Projects Available</h4>
        <p style="font-size:0.85rem;">When a customer posts an open project, it will appear here automatically.</p>
      </div>
    `;
    return;
  }

  projects.forEach(project => {
    const card = document.createElement("div");
    card.className = "project-item";

    const displayTitle = project.projectTitle || project.title || "BuildBid Project";
    const displayId = project.projectId || (project.id ? `PRJ-${project.id}` : "");
    const displayLocation = project.location || (project.city ? `${project.city}, ${project.state || ""}` : "Location Not Specified");
    const displayBudget = project.budget || (project.budgetMin && project.budgetMax ? `₹${project.budgetMin.toLocaleString("en-IN")} - ₹${project.budgetMax.toLocaleString("en-IN")}` : "Negotiable");
    const displayArea = project.builtUpArea || project.totalArea ? `${project.builtUpArea || project.totalArea} sq ft` : "";
    const displayCategory = project.projectType || project.type || "Construction";
    const displayStatus = (project.status === "OPEN" || !project.status) ? "Open for Bidding" : project.status;
    const displayDate = project.createdAt ? new Date(project.createdAt).toLocaleDateString("en-IN", { day: 'numeric', month: 'short', year: 'numeric' }) : "Recent";

    card.innerHTML = `
      <div class="project-left-side">
        <img src="${getProjectCardImage(displayCategory)}" alt="${escapeHTML(displayCategory)}" class="project-thumb" onerror="this.onerror=null; this.src='hero-building.jpg';" />
        <div class="project-titles">
          <div style="display: flex; align-items: center; gap: 8px; flex-wrap: wrap;">
            <h4 style="margin: 0; font-size: 1rem; color: #1e293b;">${escapeHTML(displayTitle)}</h4>
            ${displayId ? `<span class="project-id-badge" style="background:#f1f5f9; color:#475569; font-size:11px; font-weight:700; padding:2px 7px; border-radius:4px; font-family:monospace; border:1px solid #e2e8f0;">${escapeHTML(displayId)}</span>` : ''}
          </div>
          <p style="margin: 4px 0 2px;"><i class="fa-solid fa-location-dot" style="font-size:0.75rem; color:#94a3b8;"></i> ${escapeHTML(displayLocation)}</p>
          <div style="font-size: 0.8rem; color: #64748b; margin-top: 2px;">
            ${displayArea ? `<span>${escapeHTML(displayArea)} • </span>` : ''}
            <span>${escapeHTML(displayCategory)}</span>
          </div>
          <span style="display:inline-block; font-weight: 600; color: #047857; margin-top: 3px; font-size: 0.82rem;">Budget: ${escapeHTML(displayBudget)}</span>
        </div>
      </div>
      <div class="project-meta-col">
        <div class="meta-block">
          <span>Posted On</span>
          <strong>${escapeHTML(displayDate)}</strong>
        </div>
        <div class="meta-block">
          <span>Type</span>
          <strong>${escapeHTML(displayCategory)}</strong>
        </div>
      </div>
      <div class="project-cta" style="display: flex; flex-direction: column; gap: 6px; align-items: flex-end;">
        <span class="status-tag" style="background: #e0f2fe; color: #0369a1; font-weight: 600; font-size: 0.75rem; padding: 3px 10px; border-radius: 20px;">${escapeHTML(displayStatus)}</span>
        <div style="display: flex; gap: 6px;">
          <button class="btn-view-details" onclick="navigateToProjectDetails('${escapeHTML(displayId || project.id)}')"><i class="fa-regular fa-eye"></i> View Details</button>
          <button class="btn-bid-direct" onclick="navigateToBid('${escapeHTML(displayId || project.id)}')" style="background:#0284c7; color:#fff; border:none; padding:7px 12px; border-radius:6px; font-weight:600; font-size:0.8rem; cursor:pointer; display:inline-flex; align-items:center; gap:4px;"><i class="fa-solid fa-gavel"></i> Bid</button>
        </div>
      </div>
    `;
    container.appendChild(card);
  });
}

function handleTabFilter(status, btnElement) {
  document.querySelectorAll(".tab-btn").forEach(b => b.classList.remove("active"));
  if (btnElement) btnElement.classList.add("active");
  renderCustomerProjects(status);
}

// 4. View Details Navigation
function navigateToProjectDetails(projectId) {
  if (!projectId) return;
  window.location.href = `contractor-project-details.html?id=${encodeURIComponent(projectId)}`;
}

function openProjectModal(projectId) {
  navigateToProjectDetails(projectId);
}

function closeProjectModal() {
  const modal = document.getElementById("contractor-project-modal");
  if (modal) modal.style.display = "none";
}

// 5. Navigate to Existing Bid Flow
function navigateToBid(projectId) {
  if (!projectId) return;
  sessionStorage.setItem("selectedProjectId", projectId);
  window.location.href = `contractor-bid-builder.html?projectId=${encodeURIComponent(projectId)}`;
}

// 6. Logout
function logoutUser() {
  const localKeys = [
    "marketplaceToken", "token", "authToken", "jwtToken", "jwt_token",
    "marketplaceUser", "currentUser", "customerUser", "contractorUser",
    "loggedInUser", "userData", "buildbid_user", "buildbid_current_user",
    "customerProjects", "allListedProjects", "customerHireRequests",
    "projectDraft", "buildbid_contractor_bids", "buildbid_customer_projects",
    "buildbid_internal_requirements", "buildbid_requirement_draft",
    "buildbid_pro_avatar_cache", "buildbid_pro_avatar_cache_owner",
    "buildbid_avatar_sync_signal", "contractorProfilePhotoPreview"
  ];
  localKeys.forEach(k => localStorage.removeItem(k));
  const dynamicKeys = [];
  for (let i = 0; i < localStorage.length; i++) {
    const key = localStorage.key(i);
    if (key && (key.startsWith("buildBidDraft_") || key.startsWith("buildbid_shown_approval_popups_"))) {
      dynamicKeys.push(key);
    }
  }
  dynamicKeys.forEach(k => localStorage.removeItem(k));
  sessionStorage.clear();
  showLogoutToast(() => {
    window.location.href = "index.html";
  });
}

function escapeHTML(str) {
  if (!str) return "";
  return String(str).replace(/[&<>'"]/g, tag => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', "'": '&#39;', '"': '&quot;'
  }[tag] || tag));
}

// 7. Contractor Notifications System
function toggleContractorNotifications() {
  const dropdown = document.getElementById('contractor-notif-dropdown');
  if (!dropdown) return;
  const isHidden = dropdown.style.display === 'none' || dropdown.classList.contains('hidden');
  if (isHidden) {
    dropdown.style.display = 'block';
    dropdown.classList.remove('hidden');
    loadContractorNotifications();
  } else {
    dropdown.style.display = 'none';
    dropdown.classList.add('hidden');
  }
}

function formatContractorNotifTime(dateStr) {
  if (!dateStr) return "Just now";
  try {
    const diffMs = Date.now() - new Date(dateStr).getTime();
    if (isNaN(diffMs) || diffMs < 0) return "Just now";
    const mins = Math.floor(diffMs / 60000);
    if (mins < 1) return "Just now";
    if (mins < 60) return `${mins}m ago`;
    const hours = Math.floor(mins / 60);
    if (hours < 24) return `${hours}h ago`;
    const days = Math.floor(hours / 24);
    if (days === 1) return "Yesterday";
    return `${days}d ago`;
  } catch (e) {
    return "Recently";
  }
}

async function loadContractorNotifications() {
  const token = getCleanToken();
  const listEl = document.getElementById('contractor-notifications-list');
  const recentListEl = document.getElementById('contractor-recent-notifications-list');
  const dotEl = document.getElementById('notif-indicator');
  const badgeEl = document.getElementById('nav-badge-notifications');
  const titleEl = document.getElementById('contractor-notif-title');

  if (!token) {
    if (listEl) listEl.innerHTML = '<div style="padding: 16px; text-align: center; color: #94a3b8; font-size: 12px;">Please log in to view notifications</div>';
    if (recentListEl) recentListEl.innerHTML = '<div style="padding: 16px; text-align: center; color: #94a3b8; font-size: 12px;">Please log in to view notifications</div>';
    if (dotEl) dotEl.style.display = 'none';
    return;
  }

  try {
    const baseUrl = getApiBaseUrl();
    const res = await fetch(`${baseUrl}/api/notifications`, {
      method: "GET",
      headers: {
        "Authorization": "Bearer " + token,
        "Content-Type": "application/json"
      }
    });

    if (!res.ok) {
      if (listEl) listEl.innerHTML = '<div style="padding: 16px; text-align: center; color: #94a3b8; font-size: 12px;">Unable to load notifications</div>';
      if (recentListEl) recentListEl.innerHTML = '<div style="padding: 16px; text-align: center; color: #94a3b8; font-size: 12px;">Unable to load notifications</div>';
      return;
    }

    const data = await res.json();
    const notifs = data.notifications || [];
    const unreadCount = data.unreadCount || 0;

    // Update unread indicator & badge
    if (dotEl) dotEl.style.display = unreadCount > 0 ? 'inline-block' : 'none';
    if (badgeEl) badgeEl.textContent = unreadCount;
    if (titleEl) titleEl.textContent = `Notifications / सूचनाएं ${unreadCount > 0 ? '(' + unreadCount + ' New)' : ''}`;

    if (notifs.length === 0) {
      if (listEl) {
        listEl.innerHTML = `
          <div style="padding: 24px; text-align: center; color: #94a3b8; font-size: 12px;">
            <i class="fa-regular fa-bell-slash" style="font-size: 20px; margin-bottom: 6px; display: block; color: #cbd5e1;"></i>
            No notifications yet / अभी कोई सूचना नहीं है
          </div>
        `;
      }
      if (recentListEl) {
        recentListEl.innerHTML = `
          <div style="padding: 16px; text-align: center; color: #94a3b8; font-size: 12px;">
            <i class="fa-regular fa-bell-slash" style="font-size: 16px; margin-bottom: 4px; display: block; color: #cbd5e1;"></i>
            No notifications yet
          </div>
        `;
      }
      return;
    }

    if (listEl) {
      listEl.innerHTML = notifs.map(n => {
        const isUnread = !n.isRead;
        const type = (n.type || "").toUpperCase();
        let iconColor = "#2563eb";
        if (type.includes("ORDER") || type.includes("DIRECT_BUY")) iconColor = "#10b981";
        else if (type.includes("BID") || type.includes("PROJECT")) iconColor = "#f59e0b";

        return `
          <div onclick="handleContractorNotificationClick(${n.id}, '${escapeHTML(n.type || '')}', '${escapeHTML(n.referenceId || '')}', ${isUnread})"
               style="padding: 12px 16px; border-bottom: 1px solid #f1f5f9; cursor: pointer; transition: background 0.15s; ${isUnread ? 'background: #eff6ff;' : ''}"
               onmouseover="this.style.background='#f8fafc'" onmouseout="this.style.background='${isUnread ? '#eff6ff' : '#ffffff'}'">
            <div style="display: flex; align-items: flex-start; gap: 10px;">
              <div style="width: 8px; height: 8px; border-radius: 50%; background: ${iconColor}; margin-top: 5px; flex-shrink: 0;"></div>
              <div style="flex: 1; min-width: 0;">
                <div style="display: flex; justify-content: space-between; align-items: center;">
                  <p style="margin: 0; font-size: 12px; font-weight: 600; color: #1e293b; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">${escapeHTML(n.title || '')}</p>
                  ${isUnread ? '<span style="width: 6px; height: 6px; border-radius: 50%; background: #2563eb; margin-left: 4px; flex-shrink: 0;"></span>' : ''}
                </div>
                ${n.titleHi ? `<p style="margin: 2px 0 0; font-size: 11px; font-weight: 500; color: #475569;">${escapeHTML(n.titleHi)}</p>` : ''}
                <p style="margin: 4px 0 0; font-size: 11px; color: #64748b; line-height: 1.4;">${escapeHTML(n.message || '')}</p>
                ${n.messageHi ? `<p style="margin: 2px 0 0; font-size: 10px; color: #94a3b8; line-height: 1.4;">${escapeHTML(n.messageHi)}</p>` : ''}
                <span style="display: block; margin-top: 4px; font-size: 10px; color: #94a3b8;"><i class="fa-regular fa-clock" style="margin-right: 3px;"></i>${formatContractorNotifTime(n.createdAt)}</span>
              </div>
            </div>
          </div>
        `;
      }).join('');
    }

    if (recentListEl) {
      const recent = notifs.slice(0, 5);
      recentListEl.innerHTML = recent.map(n => {
        const isUnread = !n.isRead;
        const type = (n.type || "").toUpperCase();
        let iconClass = "blue";
        if (type.includes("ORDER") || type.includes("DIRECT_BUY")) iconClass = "green";
        else if (type.includes("BID") || type.includes("PROJECT")) iconClass = "orange";

        return `
          <div class="notif-row" onclick="handleContractorNotificationClick(${n.id}, '${escapeHTML(n.type || '')}', '${escapeHTML(n.referenceId || '')}', ${isUnread})" style="cursor: pointer;">
            <i class="fa-solid fa-circle notif-icon ${iconClass}"></i>
            <div class="notif-content" style="flex: 1; min-width: 0;">
              <p style="margin: 0; font-size: 0.78rem; font-weight: ${isUnread ? '600' : '400'}; color: #1e293b; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">${escapeHTML(n.title || '')}</p>
              <small style="color: #94a3b8; font-size: 0.7rem;">${formatContractorNotifTime(n.createdAt)}</small>
            </div>
          </div>
        `;
      }).join('');
    }

  } catch (err) {
    console.error("Contractor notification load error:", err);
    if (listEl) listEl.innerHTML = '<div style="padding: 16px; text-align: center; color: #94a3b8; font-size: 12px;">Error loading notifications</div>';
    if (recentListEl) recentListEl.innerHTML = '<div style="padding: 16px; text-align: center; color: #94a3b8; font-size: 12px;">Error loading notifications</div>';
  }
}

async function handleContractorNotificationClick(notifId, type, refId, isUnread) {
  const dropdown = document.getElementById('contractor-notif-dropdown');
  if (dropdown) {
    dropdown.style.display = 'none';
    dropdown.classList.add('hidden');
  }

  if (isUnread && notifId) {
    try {
      const baseUrl = getApiBaseUrl();
      const token = getCleanToken();
      await fetch(`${baseUrl}/api/notifications/${notifId}/read`, {
        method: "PUT",
        headers: {
          "Authorization": "Bearer " + token,
          "Content-Type": "application/json"
        }
      });
      loadContractorNotifications();
    } catch (e) {
      console.warn("Could not mark notif read:", e);
    }
  }

  const t = (type || "").toUpperCase();
  if (t.includes("ORDER") || t.includes("DIRECT_BUY")) {
    window.location.href = "my-orders.html";
  } else if (t.includes("BID") || t.includes("PROJECT")) {
    window.location.href = "contractor-projects.html";
  }
}

async function markAllContractorNotificationsRead() {
  const token = getCleanToken();
  if (!token) return;

  try {
    const baseUrl = getApiBaseUrl();
    await fetch(`${baseUrl}/api/notifications/mark-all-read`, {
      method: "PUT",
      headers: {
        "Authorization": "Bearer " + token,
        "Content-Type": "application/json"
      }
    });
    loadContractorNotifications();
  } catch (e) {
    console.error("Error marking all read:", e);
  }
}

window.addEventListener('click', (e) => {
  const wrapper = e.target.closest('.notif-dropdown-wrapper');
  if (!wrapper) {
    const dropdown = document.getElementById('contractor-notif-dropdown');
    if (dropdown) {
      dropdown.style.display = 'none';
      dropdown.classList.add('hidden');
    }
  }
});

// Profile Photo Editing Interaction (UI affordance & local preview only)
function setupProfilePhotoEditor() {
  const fileInput = document.getElementById("contractorPhotoInput") || document.getElementById("contractor-photo-input");
  const editBtn = document.getElementById("avatarCameraBtn") || document.getElementById("btn-change-photo");
  const avatarImg = document.getElementById("banner-avatar-img");

  if (editBtn && fileInput) {
    editBtn.addEventListener("click", (e) => {
      e.preventDefault();
      e.stopPropagation();
      fileInput.click();
    });
  }

  if (avatarImg && fileInput) {
    avatarImg.style.cursor = "pointer";
    avatarImg.addEventListener("click", () => {
      fileInput.click();
    });
  }

  if (fileInput) {
    fileInput.addEventListener("change", (e) => {
      const file = e.target.files && e.target.files[0];
      if (file) {
        const reader = new FileReader();
        reader.onload = (event) => {
          const previewUrl = event.target.result;
          if (avatarImg) {
            avatarImg.src = previewUrl;
          }
          try {
            sessionStorage.setItem("contractorProfilePhotoPreview", previewUrl);
          } catch (err) {
            console.warn("Could not cache profile photo preview in session storage", err);
          }
        };
        reader.readAsDataURL(file);
      }
    });
  }
}

function openEditProfile() {
  const fileInput = document.getElementById("contractorPhotoInput") || document.getElementById("contractor-photo-input");
  if (fileInput) {
    fileInput.click();
  }
}
window.openEditProfile = openEditProfile;

function syncContractorBadges() {
  const cachedProjects = sessionStorage.getItem('contractor_badge_projects');
  const cachedBids = sessionStorage.getItem('contractor_badge_bids');
  const cachedContracts = sessionStorage.getItem('contractor_badge_contracts');
  const cachedNotifs = sessionStorage.getItem('contractor_badge_notifications');

  const elProjects = document.getElementById('nav-badge-projects');
  const elBids = document.getElementById('nav-badge-bids');
  const elContracts = document.getElementById('nav-badge-contracts');
  const elNotifs = document.getElementById('nav-badge-notifications');

  if (elProjects && cachedProjects !== null) elProjects.textContent = cachedProjects;
  if (elBids && cachedBids !== null) elBids.textContent = cachedBids;
  if (elContracts && cachedContracts !== null) elContracts.textContent = cachedContracts;
  if (elNotifs && cachedNotifs !== null) elNotifs.textContent = cachedNotifs;

  const token = getCleanToken();
  if (!token) return;

  const authHeaders = {
    'Authorization': 'Bearer ' + token,
    'Accept': 'application/json'
  };

  fetch(`${API_BASE_URL}/api/contractor/projects`, { headers: authHeaders })
    .then(r => r.ok ? r.json() : null)
    .then(data => {
      if (Array.isArray(data)) {
        if (elProjects) elProjects.textContent = data.length;
        sessionStorage.setItem('contractor_badge_projects', data.length);
      }
    })
    .catch(() => {});

  fetch(`${API_BASE_URL}/api/contractor/my-bids?history=true`, { headers: authHeaders })
    .then(r => r.ok ? r.json() : null)
    .then(data => {
      if (Array.isArray(data)) {
        if (elBids) elBids.textContent = data.length;
        sessionStorage.setItem('contractor_badge_bids', data.length);
      }
    })
    .catch(() => {});

  fetch(`${API_BASE_URL}/api/contractor/my-bids/contracts`, { headers: authHeaders })
    .then(r => r.ok ? r.json() : null)
    .then(data => {
      if (Array.isArray(data)) {
        const activeContracts = data.filter(c => c.assignmentStatus === 'ACTIVE' && c.isCurrent);
        if (elContracts) elContracts.textContent = activeContracts.length;
        sessionStorage.setItem('contractor_badge_contracts', activeContracts.length);
      }
    })
    .catch(() => {});

  fetch(`${API_BASE_URL}/api/notifications`, { headers: authHeaders })
    .then(r => r.ok ? r.json() : null)
    .then(data => {
      if (data && typeof data.unreadCount === 'number') {
        if (elNotifs) elNotifs.textContent = data.unreadCount;
        sessionStorage.setItem('contractor_badge_notifications', data.unreadCount);
        const dot = document.getElementById('notif-indicator');
        if (dot) dot.style.display = data.unreadCount > 0 ? 'inline-block' : 'none';
      }
    })
    .catch(() => {});
}

// Bootstrapping
document.addEventListener("DOMContentLoaded", () => {
  localStorage.removeItem("buildbid_current_user");

  syncContractorBadges();

  const contractor = getLoggedInContractor();
  if (contractor) {
    renderContractorDashboard(contractor);
    verifyContractorSession().then(ok => {
      if (ok) {
        loadContractorProjects();
      }
    });
  }
  setupProfilePhotoEditor();
  loadContractorNotifications();
  checkContractorOrderApprovals();
});

async function checkContractorOrderApprovals() {
  const token = getCleanToken();
  if (!token) return;

  let userId = "default";
  try {
    const rawUser = localStorage.getItem("currentUser") || 
                    localStorage.getItem("contractorUser") || 
                    localStorage.getItem("loggedInUser") || "{}";
    const user = JSON.parse(rawUser);
    userId = user.id || user.email || user.username || "default";
  } catch (e) {}

  const storageKey = `buildbid_shown_approval_popups_${userId}`;
  let shownPopups = [];
  try {
    shownPopups = JSON.parse(localStorage.getItem(storageKey) || "[]");
    if (!Array.isArray(shownPopups)) shownPopups = [];
  } catch (e) {
    shownPopups = [];
  }

  try {
    const baseUrl = getApiBaseUrl();
    const res = await fetch(`${baseUrl}/api/material-orders/customer`, {
      headers: {
        "Authorization": "Bearer " + token,
        "Accept": "application/json"
      }
    });
    if (!res.ok) return;
    const orders = await res.json();
    if (!Array.isArray(orders)) return;

    const newAccepted = orders.filter(o => {
      const status = (o.orderStatus || o.status || "").toUpperCase();
      const isAccepted = status && !["WAITING_FOR_ACCEPTANCE", "CANCELLED", "DECLINED", "REJECTED", "NEW", "DRAFT"].includes(status);
      if (!isAccepted) return false;
      const key = String(o.orderCode || o.orderId || o.id || "");
      return key && !shownPopups.includes(key);
    });

    if (newAccepted.length === 0) return;

    newAccepted.forEach(o => {
      const key = String(o.orderCode || o.orderId || o.id || "");
      if (key && !shownPopups.includes(key)) {
        shownPopups.push(key);
      }
    });

    localStorage.setItem(storageKey, JSON.stringify(shownPopups));
    showContractorOrderAcceptedModal();
  } catch (err) {
    // Non-blocking
  }
}

function showContractorOrderAcceptedModal() {
  let modal = document.getElementById("orderAcceptedPopupModal");
  if (!modal) {
    const modalHTML = `
      <div class="modal-backdrop-overlay active" id="orderAcceptedPopupModal" style="position: fixed; inset: 0; z-index: 10050; background: rgba(11, 25, 44, 0.7); backdrop-filter: blur(8px); display: flex; align-items: center; justify-content: center; padding: 20px;">
        <div style="background: #ffffff; border-radius: 16px; width: 100%; max-width: 460px; text-align: center; overflow: hidden; box-shadow: 0 20px 50px rgba(0,0,0,0.25);">
          <div style="padding: 32px 28px 24px; display: flex; flex-direction: column; align-items: center;">
            <div style="width: 64px; height: 64px; border-radius: 50%; background: #ecfdf5; border: 2.5px solid #a7f3d0; display: flex; align-items: center; justify-content: center; color: #059669; font-size: 32px; margin-bottom: 18px;">
              <i class="fa-solid fa-circle-check"></i>
            </div>
            <h3 style="font-size: 20px; font-weight: 800; color: #0f172a; margin: 0 0 10px; letter-spacing: -0.3px;">
              Order Accepted Successfully!
            </h3>
            <p style="font-size: 14px; color: #475569; line-height: 1.55; margin: 0 0 24px;">
              Your order has been approved and allocated to the seller. Please check your My Orders section for complete order details.
            </p>
            <div style="display: flex; gap: 12px; width: 100%; justify-content: center;">
              <button type="button" onclick="document.getElementById('orderAcceptedPopupModal').remove()" style="min-width: 140px; justify-content: center; padding: 11px 28px; font-size: 14px; font-weight: 700; border-radius: 8px; background: #059669; border: none; color: #ffffff; cursor: pointer;">
                OK
              </button>
            </div>
          </div>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML("beforeend", modalHTML);
  }
}




function showLogoutToast(callback, customTitle, customMessage) {
  let toast = document.getElementById("custom-toast");
  if (!toast) {
    toast = document.createElement("div");
    toast.id = "custom-toast";
    toast.className = "toast-card";
    toast.innerHTML = `
      <div class="toast-icon">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M20 6L9 17l-5-5"></path>
        </svg>
      </div>
      <div class="toast-body">
        <h4 id="toast-title" class="toast-title">Logout Successful</h4>
        <p id="toast-message" class="toast-message">You have logged out successfully. — सफलतापूर्वक लॉगआउट किया गया।</p>
      </div>
      <button class="toast-close" type="button" aria-label="Close notification">&times;</button>
    `;
    toast.style.cssText = "position:fixed;top:25px;right:25px;z-index:999999;min-width:280px;max-width:380px;display:flex;align-items:center;gap:12px;padding:12px 16px;background:#ffffff;border:1px solid #e2e8f0;border-radius:13px;box-shadow:0 18px 40px rgba(15,23,42,0.13),0 3px 9px rgba(15,23,42,0.05);transition:all 0.3s cubic-bezier(0.4,0,0.2,1);opacity:0;transform:translateY(-20px);pointer-events:none;font-family:'Inter',system-ui,sans-serif;";
    const iconEl = toast.querySelector(".toast-icon");
    if (iconEl) iconEl.style.cssText = "width:38px;height:38px;flex-shrink:0;display:flex;align-items:center;justify-content:center;background:#ecfdf5;color:#10b981;border-radius:8px;";
    const titleEl = toast.querySelector(".toast-title");
    if (titleEl) titleEl.style.cssText = "margin:0;color:#1e293b;font-size:14px;font-weight:700;";
    const msgEl = toast.querySelector(".toast-message");
    if (msgEl) msgEl.style.cssText = "margin:2px 0 0 0;color:#64748b;font-size:12px;";
    const closeEl = toast.querySelector(".toast-close");
    if (closeEl) closeEl.style.cssText = "background:none;border:none;font-size:18px;color:#94a3b8;cursor:pointer;";
    document.body.appendChild(toast);
  }

  const titleEl = document.getElementById("toast-title");
  if (titleEl) titleEl.innerText = customTitle || "Logout Successful";
  const msgEl = document.getElementById("toast-message");
  if (msgEl) msgEl.innerText = customMessage || "You have logged out successfully. — सफलतापूर्वक लॉगआउट किया गया।";

  void toast.offsetHeight;
  toast.classList.add("show");
  toast.style.opacity = "1";
  toast.style.transform = "translateY(0)";
  toast.style.pointerEvents = "auto";

  let navigated = false;
  const navigateOnce = () => {
    if (navigated) return;
    navigated = true;
    toast.classList.remove("show");
    toast.style.opacity = "0";
    toast.style.transform = "translateY(-20px)";
    toast.style.pointerEvents = "none";
    if (typeof callback === "function") callback();
    else window.location.href = "index.html";
  };

  const closeBtn = toast.querySelector(".toast-close");
  if (closeBtn) {
    closeBtn.onclick = (e) => {
      e.stopPropagation();
      navigateOnce();
    };
  }

  setTimeout(navigateOnce, 1200);
}
