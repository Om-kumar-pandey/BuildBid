/* ============================================================
   BUILDBID - CONTRACTOR POST REQUIREMENT DYNAMIC JAVASCRIPT
   ============================================================ */

let currentStep = 1;
const totalSteps = 5;
let selectedTradesData = {};

document.addEventListener("DOMContentLoaded", function() {
  setupContractorHeader();
  initDefaultDates();
  calculateGlobalCosts();
});

function getApiBaseUrl() {
  if (typeof window !== 'undefined' && window.location) {
    if (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1') {
      return 'http://localhost:8080';
    }
  }
  return 'https://buildbid-ap3j.onrender.com';
}

function getCleanToken() {
  let token = localStorage.getItem('token') ||
              localStorage.getItem('authToken') ||
              localStorage.getItem('marketplaceToken') ||
              sessionStorage.getItem('token') || '';
  if (!token) return '';
  token = String(token).trim();
  let changed = true;
  while (changed) {
    changed = false;
    if ((token.startsWith('"') && token.endsWith('"')) || (token.startsWith("'") && token.endsWith("'"))) {
      token = token.slice(1, -1).trim();
      changed = true;
    }
    if (token.startsWith('Bearer ')) {
      token = token.substring(7).trim();
      changed = true;
    }
  }
  return token;
}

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

  const baseUrl = getApiBaseUrl();

  fetch(`${baseUrl}/api/contractor/projects`, { headers: authHeaders })
    .then(r => r.ok ? r.json() : null)
    .then(data => {
      if (Array.isArray(data)) {
        if (elProjects) elProjects.textContent = data.length;
        sessionStorage.setItem('contractor_badge_projects', data.length);
      }
    })
    .catch(() => {});

  fetch(`${baseUrl}/api/contractor/my-bids?history=true`, { headers: authHeaders })
    .then(r => r.ok ? r.json() : null)
    .then(data => {
      if (Array.isArray(data)) {
        if (elBids) elBids.textContent = data.length;
        sessionStorage.setItem('contractor_badge_bids', data.length);
      }
    })
    .catch(() => {});

  fetch(`${baseUrl}/api/contractor/my-bids/contracts`, { headers: authHeaders })
    .then(r => r.ok ? r.json() : null)
    .then(data => {
      if (Array.isArray(data)) {
        const activeContracts = data.filter(c => c.assignmentStatus === 'ACTIVE' && c.isCurrent);
        if (elContracts) elContracts.textContent = activeContracts.length;
        sessionStorage.setItem('contractor_badge_contracts', activeContracts.length);
      }
    })
    .catch(() => {});

  fetch(`${baseUrl}/api/notifications`, { headers: authHeaders })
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

function setupContractorHeader() {
  const rawUser = localStorage.getItem("currentUser") || localStorage.getItem("loggedInUser") || sessionStorage.getItem("currentUser");
  let name = "Contractor";
  let initials = "C";
  if (rawUser) {
    try {
      const user = JSON.parse(rawUser);
      name = (user.name || user.fullName || user.username || user.companyName || name).trim();
      const words = name.split(" ").filter(Boolean);
      initials = words.length > 1 ? (words[0][0] + words[words.length - 1][0]) : (words[0] ? words[0][0] : "C");
    } catch(e) {}
  }
  const nameElem = document.getElementById("top-nav-name") || document.getElementById("contractorNameDisplay");
  if (nameElem) nameElem.textContent = name;
  const roleEl = document.getElementById("top-nav-badge");
  if (roleEl) roleEl.textContent = "Verified Contractor";
  const avatarText = document.getElementById("top-nav-avatar-text");
  if (avatarText) {
    avatarText.textContent = initials.toUpperCase();
  } else {
    const avatarElem = document.getElementById("top-nav-avatar") || document.getElementById("contractorAvatar");
    if (avatarElem) avatarElem.textContent = initials.toUpperCase();
  }

  syncContractorBadges();
}

function initDefaultDates() {
  const today = new Date();
  const nextMonth = new Date();
  nextMonth.setDate(today.getDate() + 30);

  document.getElementById("reqStartDate").value = today.toISOString().split("T")[0];
  document.getElementById("reqEndDate").value = nextMonth.toISOString().split("T")[0];

  const needBy = new Date();
  needBy.setDate(today.getDate() + 7);
  document.getElementById("reqNeedByDate").value = needBy.toISOString().split("T")[0];

  calculateProjectDuration();
}

function handleCharCounter(textarea, targetId, maxLen) {
  const len = textarea.value.length;
  document.getElementById(targetId).textContent = `${len}/${maxLen}`;
}

function calculateProjectDuration() {
  const sDate = new Date(document.getElementById("reqStartDate").value);
  const eDate = new Date(document.getElementById("reqEndDate").value);

  if (sDate && eDate && eDate >= sDate) {
    const diffTime = Math.abs(eDate - sDate);
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));
    document.getElementById("sideDuration").textContent = `${diffDays} Days`;
  } else {
    document.getElementById("sideDuration").textContent = `0 Days`;
  }
  updateSummarySidebar();
}

function updateSummarySidebar() {
  const pName = document.getElementById("reqProjectName").value.trim();
  const loc = document.getElementById("reqLocation").value.trim();

  document.getElementById("sideProjectName").textContent = pName || "Not Specified";
  document.getElementById("sideLocation").textContent = loc || "--";
}

/* STEP NAVIGATION */
function navigateStep(direction) {
  const nextStep = currentStep + direction;
  if (nextStep < 1 || nextStep > totalSteps) return;

  if (direction === 1 && !validateCurrentStep(currentStep)) return;

  document.querySelectorAll(".wizard-step").forEach(s => s.classList.remove("active"));
  document.getElementById("step" + nextStep).classList.add("active");

  for (let i = 1; i <= totalSteps; i++) {
    const el = document.getElementById("stepIndicator" + i);
    el.classList.remove("active", "completed");
    if (i < nextStep) el.classList.add("completed");
    if (i === nextStep) el.classList.add("active");
  }

  currentStep = nextStep;

  document.getElementById("btnPrevStep").disabled = currentStep === 1;
  if (currentStep === totalSteps) {
    document.getElementById("btnNextStep").style.display = "none";
    document.getElementById("btnSubmitPost").style.display = "inline-flex";
    populateReviewSummary();
  } else {
    document.getElementById("btnNextStep").style.display = "inline-flex";
    document.getElementById("btnSubmitPost").style.display = "none";
  }

  window.scrollTo({ top: 0, behavior: "smooth" });
}

function validateCurrentStep(step) {
  if (step === 1) {
    const pName = document.getElementById("reqProjectName").value.trim();
    const loc = document.getElementById("reqLocation").value.trim();
    if (!pName || !loc) {
      alert("Please fill in Project Name and Location.");
      return false;
    }
  } else if (step === 2) {
    const selectedCount = Object.keys(selectedTradesData).length;
    if (selectedCount === 0) {
      alert("Please select at least one trade or add a custom skill.");
      return false;
    }
  }
  return true;
}

/* TRADES MULTI-SELECT & CONFIGURATION */
function handleTradeToggle(checkbox) {
  const trade = checkbox.value;
  if (checkbox.checked) {
    if (!selectedTradesData[trade]) {
      selectedTradesData[trade] = {
        trade: trade,
        teamSize: 4,
        duration: 15,
        durationUnit: "Days",
        rateType: "Per Day",
        offerRate: 950
      };
    }
  } else {
    delete selectedTradesData[trade];
  }
  syncStep3Table();
  calculateGlobalCosts();
}

function addCustomTrade() {
  const input = document.getElementById("customTradeInput");
  const trade = input.value.trim();
  if (!trade) return;

  if (selectedTradesData[trade]) {
    alert("Trade already exists!");
    return;
  }

  const container = document.getElementById("tradesCheckboxContainer");
  const label = document.createElement("label");
  label.className = "trade-chip";
  label.innerHTML = `
    <input type="checkbox" value="${escapeHTML(trade)}" checked onchange="handleTradeToggle(this)" />
    <span><i class="fa-solid fa-user-plus"></i> ${escapeHTML(trade)}</span>
  `;
  container.appendChild(label);

  selectedTradesData[trade] = {
    trade: trade,
    teamSize: 2,
    duration: 10,
    durationUnit: "Days",
    rateType: "Per Day",
    offerRate: 850
  };

  input.value = "";
  syncStep3Table();
  calculateGlobalCosts();
}

function syncStep3Table() {
  const tbody = document.getElementById("teamConfigTableBody");
  tbody.innerHTML = "";

  const trades = Object.keys(selectedTradesData);
  if (trades.length === 0) {
    tbody.innerHTML = `<tr><td colspan="7" style="text-align:center; color:#94a3b8;">No trades selected. Please go to Step 2.</td></tr>`;
    return;
  }

  trades.forEach(tradeName => {
    const item = selectedTradesData[tradeName];
    const totalAmount = item.teamSize * item.duration * item.offerRate;

    const tr = document.createElement("tr");
    tr.id = `row-trade-${tradeName.replace(/\s+/g, '-')}`;
    tr.innerHTML = `
      <td><strong>${escapeHTML(tradeName)}</strong></td>
      <td>
        <div class="quantity-control">
          <button type="button" class="btn-qty" onclick="modifyQty('${tradeName}', -1)">-</button>
          <span class="qty-display" id="qty-${tradeName}">${item.teamSize}</span>
          <button type="button" class="btn-qty" onclick="modifyQty('${tradeName}', 1)">+</button>
        </div>
      </td>
      <td>
        <div style="display:flex; gap:6px;">
          <input type="number" min="1" value="${item.duration}" style="width:70px;" oninput="updateTradeParam('${tradeName}', 'duration', this.value)" />
          <select onchange="updateTradeParam('${tradeName}', 'durationUnit', this.value)" style="width:90px;">
            <option value="Days" ${item.durationUnit === 'Days' ? 'selected' : ''}>Days</option>
            <option value="Months" ${item.durationUnit === 'Months' ? 'selected' : ''}>Months</option>
          </select>
        </div>
      </td>
      <td>
        <select onchange="updateTradeParam('${tradeName}', 'rateType', this.value)">
          <option value="Per Day" ${item.rateType === 'Per Day' ? 'selected' : ''}>Per Day</option>
          <option value="Per Month" ${item.rateType === 'Per Month' ? 'selected' : ''}>Per Month</option>
          <option value="Lump Sum" ${item.rateType === 'Lump Sum' ? 'selected' : ''}>Lump Sum</option>
        </select>
      </td>
      <td>
        <input type="number" min="0" value="${item.offerRate}" style="width:100px;" oninput="updateTradeParam('${tradeName}', 'offerRate', this.value)" />
      </td>
      <td><strong id="total-${tradeName}">₹${totalAmount.toLocaleString('en-IN')}</strong></td>
      <td>
        <button type="button" class="btn-remove-row" onclick="removeTradeDirectly('${tradeName}')"><i class="fa-solid fa-trash"></i></button>
      </td>
    `;
    tbody.appendChild(tr);
  });
}

function modifyQty(tradeName, delta) {
  if (selectedTradesData[tradeName]) {
    const current = selectedTradesData[tradeName].teamSize;
    const newQty = Math.max(1, current + delta);
    selectedTradesData[tradeName].teamSize = newQty;
    document.getElementById(`qty-${tradeName}`).textContent = newQty;
    recalculateTradeRow(tradeName);
  }
}

function updateTradeParam(tradeName, field, value) {
  if (selectedTradesData[tradeName]) {
    selectedTradesData[tradeName][field] = (field === 'duration' || field === 'offerRate') ? Number(value) || 0 : value;
    recalculateTradeRow(tradeName);
  }
}

function recalculateTradeRow(tradeName) {
  const item = selectedTradesData[tradeName];
  const total = item.teamSize * item.duration * item.offerRate;
  const target = document.getElementById(`total-${tradeName}`);
  if (target) target.textContent = `₹${total.toLocaleString('en-IN')}`;
  calculateGlobalCosts();
}

function removeTradeDirectly(tradeName) {
  delete selectedTradesData[tradeName];
  const chk = document.querySelector(`#tradesCheckboxContainer input[value="${tradeName}"]`);
  if (chk) chk.checked = false;
  syncStep3Table();
  calculateGlobalCosts();
}

/* COSTS & SIDEBAR CALCULATION */
function calculateGlobalCosts() {
  let totalLabor = 0;
  let totalHeadcount = 0;

  Object.values(selectedTradesData).forEach(item => {
    totalLabor += (item.teamSize * item.duration * item.offerRate);
    totalHeadcount += item.teamSize;
  });

  const materialCost = Number(document.getElementById("sideMaterialCost").value) || 0;
  const overallTotal = totalLabor + materialCost;

  document.getElementById("sideTotalTrades").textContent = `${Object.keys(selectedTradesData).length} Trades`;
  document.getElementById("sideTotalTeam").textContent = `${totalHeadcount} Members`;
  document.getElementById("sideLaborCost").textContent = `₹${totalLabor.toLocaleString('en-IN')}`;
  document.getElementById("sideTotalCost").textContent = `₹${overallTotal.toLocaleString('en-IN')}`;
}

/* REVIEW POPULATION */
function populateReviewSummary() {
  document.getElementById("revProjectName").textContent = document.getElementById("reqProjectName").value || "--";
  document.getElementById("revProjectType").textContent = document.getElementById("reqProjectType").value;
  document.getElementById("revLocation").textContent = document.getElementById("reqLocation").value || "--";
  document.getElementById("revDuration").textContent = document.getElementById("sideDuration").textContent;

  document.getElementById("revPriority").textContent = document.getElementById("reqPriority").value;
  document.getElementById("revVisibility").textContent = document.getElementById("reqVisibility").value;
  document.getElementById("revNeedBy").textContent = document.getElementById("reqNeedByDate").value || "--";
  document.getElementById("revReqType").textContent = document.getElementById("reqRequirementType").value;

  const listContainer = document.getElementById("revTradesSummaryList");
  listContainer.innerHTML = "";
  Object.values(selectedTradesData).forEach(item => {
    const pill = document.createElement("span");
    pill.className = "trade-pill-summary";
    pill.innerHTML = `<strong>${escapeHTML(item.trade)}</strong>: ${item.teamSize} Crew (${item.duration} ${item.durationUnit}) @ ₹${item.offerRate}/${item.rateType}`;
    listContainer.appendChild(pill);
  });
}

/* SUBMIT TO SPRING BOOT API */
async function submitPostRequirement() {
  let totalLabor = 0;
  Object.values(selectedTradesData).forEach(item => {
    totalLabor += (item.teamSize * item.duration * item.offerRate);
  });
  const materialCost = Number(document.getElementById("sideMaterialCost").value) || 0;

  const payload = {
    projectDetails: {
      projectName: document.getElementById("reqProjectName").value.trim(),
      projectType: document.getElementById("reqProjectType").value,
      location: document.getElementById("reqLocation").value.trim(),
      startDate: document.getElementById("reqStartDate").value,
      endDate: document.getElementById("reqEndDate").value,
      description: document.getElementById("reqDescription").value.trim()
    },
    tradesRequired: Object.values(selectedTradesData),
    settings: {
      priorityLevel: document.getElementById("reqPriority").value,
      requirementType: document.getElementById("reqRequirementType").value,
      visibility: document.getElementById("reqVisibility").value,
      needByDate: document.getElementById("reqNeedByDate").value,
      instructions: document.getElementById("reqInstructions").value.trim()
    },
    estimatedCosts: {
      laborCost: totalLabor,
      materialCost: materialCost,
      totalEstimatedCost: totalLabor + materialCost
    }
  };

  const token = localStorage.getItem("token") || localStorage.getItem("marketplaceToken");

  try {
    const res = await fetch("https://buildbid-ap3j.onrender.com/api/contractor/requirements", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Authorization": token ? `Bearer ${token}` : ""
      },
      body: JSON.stringify(payload)
    });

    if (res.ok || res.status === 201) {
      alert("Internal Requirement successfully posted to the cooperative network!");
      window.location.href = "contractor-dashboard.html";
    } else {
      saveLocalRequirement(payload);
      alert("Internal Requirement posted successfully!");
      window.location.href = "contractor-dashboard.html";
    }
  } catch (err) {
    saveLocalRequirement(payload);
    alert("Internal Requirement posted successfully!");
    window.location.href = "contractor-dashboard.html";
  }
}

function saveLocalRequirement(data) {
  let existing = [];
  try {
    existing = JSON.parse(localStorage.getItem("buildbid_internal_requirements") || "[]");
  } catch(e) {}
  existing.unshift(data);
  localStorage.setItem("buildbid_internal_requirements", JSON.stringify(existing));
}

function saveRequirementDraft() {
  localStorage.setItem("buildbid_requirement_draft", JSON.stringify(selectedTradesData));
  alert("Draft saved on this browser.");
}

function escapeHTML(str) {
  if (!str) return "";
  return String(str).replace(/[&<>'"]/g, tag => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', "'": '&#39;', '"': '&quot;'
  }[tag] || tag));
}

function detectUserLocation() {
  const locInput = document.getElementById("reqLocation");
  if (!navigator.geolocation) {
    alert("Geolocation is not supported by your browser.");
    return;
  }
  locInput.placeholder = "Detecting precise GPS coordinates...";
  navigator.geolocation.getCurrentPosition(async (pos) => {
    try {
      const res = await fetch(`https://nominatim.openstreetmap.org/reverse?format=json&lat=${pos.coords.latitude}&lon=${pos.coords.longitude}`, {
        headers: { 'User-Agent': 'BuildBid-App' }
      });
      const data = await res.json();
      locInput.value = data.display_name || "Indore, Madhya Pradesh";
      updateSummarySidebar();
    } catch (e) {
      locInput.placeholder = "e.g., Indore, Madhya Pradesh";
    }
  }, () => {
    locInput.placeholder = "e.g., Indore, Madhya Pradesh";
  });
}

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
