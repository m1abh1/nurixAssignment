const API_BASE = "http://localhost:8080";
const POLL_INTERVAL = 5000;

let API_KEY = localStorage.getItem("apiKey") || "";
let TENANT_ID = localStorage.getItem("tenantId") || "";

// view state
let viewMode = "active";  // "active" or "dlq"
let filterMode = "my";    // "my" or "all" (for active only)
let statusFilter = "";    // PENDING / RUNNING / COMPLETED / ERROR / ""

let pollHandle = null;
let currentDetailJobId = null;
let currentDetailIsDlq = false;

// DOM refs
const authScreen = document.getElementById("authScreen");
const dashboardScreen = document.getElementById("dashboardScreen");

const loginApiKey = document.getElementById("loginApiKey");
const loginTenantId = document.getElementById("loginTenantId");
const loginBtn = document.getElementById("loginBtn");
const authError = document.getElementById("authError");

const settingsBtn = document.getElementById("settingsBtn");
const settingsPanel = document.getElementById("settingsPanel");
const settingsApiKey = document.getElementById("settingsApiKey");
const settingsTenantId = document.getElementById("settingsTenantId");
const saveSettingsBtn = document.getElementById("saveSettingsBtn");
const closeSettingsBtn = document.getElementById("closeSettingsBtn");

const tenantBadge = document.getElementById("tenantBadge");

const leftPanel = document.getElementById("leftPanel");

const activeJobsBtn = document.getElementById("activeJobsBtn");
const dlqJobsBtn = document.getElementById("dlqJobsBtn");

const myRequestsBtn = document.getElementById("myRequestsBtn");
const allRequestsBtn = document.getElementById("allRequestsBtn");
const statusDropdown = document.getElementById("statusDropdown");
const applyFiltersBtn = document.getElementById("applyFiltersBtn");
const filterBar = document.getElementById("filterBar");

const centerTitle = document.getElementById("centerTitle");
const detailTitle = document.getElementById("detailTitle");

const jobForm = document.getElementById("jobForm");
const idempotencyKeyInput = document.getElementById("idempotencyKey");
const operationTypeInput = document.getElementById("operationType");
const operationInputInput = document.getElementById("operationInput");
const maxRetriesInput = document.getElementById("maxRetries");
const delaySecondsInput = document.getElementById("delaySeconds");
const createResult = document.getElementById("createResult");

const refreshBtn = document.getElementById("refreshBtn");

const jobsTableBody = document.querySelector("#jobsTable tbody");
const jobsEmpty = document.getElementById("jobsEmpty");
const theadActive = document.getElementById("theadActive");
const theadDlq = document.getElementById("theadDlq");

const detailContent = document.getElementById("detailContent");
const retryBtn = document.getElementById("retryBtn");
const closeDetail = document.getElementById("closeDetail");
const copyJobIdBtn = document.getElementById("copyJobIdBtn");

// Helpers
function headers() {
  return {
    "Content-Type": "application/json",
    "X-API-KEY": API_KEY,
    "X-Tenant-ID": TENANT_ID
  };
}

function showAuth() {
  authScreen.style.display = "flex";
  dashboardScreen.style.display = "none";
  if (pollHandle) clearInterval(pollHandle);
}

function showDashboard() {
  authScreen.style.display = "none";
  dashboardScreen.style.display = "block";
  tenantBadge.textContent = `Tenant: ${TENANT_ID}`;
  updateViewModeUI();
  fetchList();
  if (pollHandle) clearInterval(pollHandle);
  pollHandle = setInterval(fetchList, POLL_INTERVAL);
}

// INIT: login state
if (API_KEY && TENANT_ID) {
  loginApiKey.value = API_KEY;
  loginTenantId.value = TENANT_ID;
  showDashboard();
} else {
  showAuth();
}

// LOGIN
loginBtn.onclick = () => {
  const apiKey = loginApiKey.value.trim();
  const tenant = loginTenantId.value.trim();
  authError.textContent = "";

  if (!apiKey || !tenant) {
    authError.textContent = "Both API Key and Tenant ID are required.";
    return;
  }

  API_KEY = apiKey;
  TENANT_ID = tenant;
  localStorage.setItem("apiKey", API_KEY);
  localStorage.setItem("tenantId", TENANT_ID);

  settingsApiKey.value = API_KEY;
  settingsTenantId.value = TENANT_ID;

  showDashboard();
};

// SETTINGS
settingsBtn.onclick = () => {
  settingsPanel.style.display = "block";
  settingsApiKey.value = API_KEY;
  settingsTenantId.value = TENANT_ID;
};

closeSettingsBtn.onclick = () => {
  settingsPanel.style.display = "none";
};

saveSettingsBtn.onclick = () => {
  const k = settingsApiKey.value.trim();
  const t = settingsTenantId.value.trim();
  if (!k || !t) {
    alert("API Key and Tenant ID cannot be empty.");
    return;
  }
  API_KEY = k;
  TENANT_ID = t;
  localStorage.setItem("apiKey", API_KEY);
  localStorage.setItem("tenantId", TENANT_ID);
  tenantBadge.textContent = `Tenant: ${TENANT_ID}`;
  alert("Settings saved.");
};

// VIEW TOGGLE: ACTIVE / DLQ
activeJobsBtn.onclick = () => {
  viewMode = "active";
  updateViewModeUI();
  fetchList();
};

dlqJobsBtn.onclick = () => {
  viewMode = "dlq";
  updateViewModeUI();
  fetchList();
};

function updateViewModeUI() {
  // Tabs
  activeJobsBtn.classList.toggle("active", viewMode === "active");
  dlqJobsBtn.classList.toggle("active", viewMode === "dlq");

  // Left panel + filters + titles
  if (viewMode === "active") {
    leftPanel.style.display = "flex";
    filterBar.style.display = "flex";
    centerTitle.textContent = "Jobs";
    detailTitle.textContent = "Job Details";
    jobsEmpty.textContent = "No jobs found";

    theadActive.style.display = "";
    theadDlq.style.display = "none";
  } else {
    leftPanel.style.display = "none";
    filterBar.style.display = "none";
    centerTitle.textContent = "Dead Letter Jobs";
    detailTitle.textContent = "DLQ Details";
    jobsEmpty.textContent = "No dead letter jobs";

    theadActive.style.display = "none";
    theadDlq.style.display = "";
  }

  // Clear table and detail when switching
  jobsTableBody.innerHTML = "";
  jobsEmpty.style.display = "block";
  detailContent.textContent = "Select a job";
  retryBtn.style.display = "none";
  copyJobIdBtn.disabled = true;
  currentDetailJobId = null;
  currentDetailIsDlq = false;
}

// FILTER BAR: ACTIVE MODE
myRequestsBtn.onclick = () => {
  filterMode = "my";
  myRequestsBtn.classList.add("active");
  allRequestsBtn.classList.remove("active");
};

allRequestsBtn.onclick = () => {
  filterMode = "all";
  allRequestsBtn.classList.add("active");
  myRequestsBtn.classList.remove("active");
};

applyFiltersBtn.onclick = () => {
  statusFilter = statusDropdown.value;
  fetchList();
};

// CREATE JOB
jobForm.onsubmit = async (e) => {
  e.preventDefault();
  createResult.textContent = "";

  const body = {
    idempotencyKey: idempotencyKeyInput.value.trim() || null,
    payload: {
      operation: operationTypeInput.value,
      input: operationInputInput.value
    },
    maxRetries: Number(maxRetriesInput.value || 0),
    delayIntervalSeconds: Number(delaySecondsInput.value || 0)
  };

  createResult.textContent = "Creating job...";

  try {
    const res = await fetch(`${API_BASE}/api/jobs`, {
      method: "POST",
      headers: headers(),
      body: JSON.stringify(body)
    });

    if (!res.ok) {
      const txt = await res.text();
      createResult.textContent = `Error: ${res.status} ${txt}`;
      return;
    }

    const data = await res.json();
    createResult.textContent = `Job created: ${data.jobId}`;
    currentDetailJobId = data.jobId;
    currentDetailIsDlq = false;
    fetchList();
    fetchActiveJobDetail(data.jobId);
  } catch (err) {
    console.error("create job error", err);
    createResult.textContent = "Network error while creating job.";
  }
};

// REFRESH
refreshBtn.onclick = () => fetchList();

// FETCH (mode-aware)
function fetchList() {
  if (!API_KEY || !TENANT_ID) {
    showAuth();
    return;
  }

  if (viewMode === "active") {
    return fetchActiveJobs();
  } else {
    return fetchDlqJobs();
  }
}

// FETCH ACTIVE JOBS
async function fetchActiveJobs() {
  const params = new URLSearchParams();
  if (filterMode === "my") {
    params.append("tenantId", TENANT_ID);
  }
  if (statusFilter) {
    params.append("status", statusFilter);
  }

  try {
    const res = await fetch(`${API_BASE}/api/jobs?${params.toString()}`, {
      method: "GET",
      headers: headers()
    });

    if (!res.ok) {
      console.warn("Failed to fetch jobs", res.status);
      return;
    }

    const jobs = await res.json();
    renderActiveJobs(jobs || []);
  } catch (err) {
    console.error("fetchActiveJobs error", err);
  }
}

function renderActiveJobs(jobs) {
  jobsTableBody.innerHTML = "";

  if (!jobs.length) {
    jobsEmpty.style.display = "block";
    return;
  }
  jobsEmpty.style.display = "none";

  jobs.forEach(job => {
    const tr = document.createElement("tr");
    const updated = job.updatedAt || "-";
    const op = job.operationRequest?.operation || "-";
    const retries = job.retries ?? "-";

    tr.innerHTML = `
      <td><code>${job.jobId}</code></td>
      <td><span class="status-${job.status}">${job.status}</span></td>
      <td>${retries}</td>
      <td>${op}</td>
      <td>${updated}</td>
      <td><button class="ghost-btn view-btn" data-id="${job.jobId}">View</button></td>
    `;
    jobsTableBody.appendChild(tr);
  });

  document.querySelectorAll(".view-btn").forEach(btn => {
    btn.onclick = () => {
      const id = btn.dataset.id;
      if (!id) return;
      currentDetailJobId = id;
      currentDetailIsDlq = false;
      fetchActiveJobDetail(id);
    };
  });
}

// FETCH SINGLE ACTIVE JOB
async function fetchActiveJobDetail(id) {
  try {
    const res = await fetch(`${API_BASE}/api/jobs/${encodeURIComponent(id)}`, {
      method: "GET",
      headers: headers()
    });

    if (!res.ok) {
      detailContent.textContent = `Failed to load job: ${res.status}`;
      return;
    }

    const job = await res.json();
    showActiveJobDetail(job);
  } catch (err) {
    console.error("fetchActiveJobDetail error", err);
    detailContent.textContent = "Network error while loading job.";
  }
}

function showActiveJobDetail(job) {
  const lines = [];
  lines.push(`Job ID: ${job.jobId}`);
  lines.push(`Status: ${job.status}`);
  lines.push(`Retries: ${job.retries}`);
  lines.push(`Tenant: ${job.tenantId || "-"}`);
  lines.push(`Created: ${job.createdAt || "-"}`);
  lines.push(`Updated: ${job.updatedAt || "-"}`);

  if (job.operationRequest) {
    lines.push("");
    lines.push("Operation Request:");
    lines.push(JSON.stringify(job.operationRequest, null, 2));
  }

  if (job.result) {
    lines.push("");
    lines.push("Result:");
    lines.push(job.result);
  }

  if (job.errorMessage) {
    lines.push("");
    lines.push("Error:");
    lines.push(job.errorMessage);
  }

  detailContent.textContent = lines.join("\n");

  copyJobIdBtn.disabled = !job.jobId;
  copyJobIdBtn.onclick = () => {
    if (!job.jobId) return;
    navigator.clipboard.writeText(job.jobId).catch(console.error);
  };

  // Retry only if ERROR
  if (String(job.status).toUpperCase() === "ERROR") {
    retryBtn.style.display = "inline-block";
  } else {
    retryBtn.style.display = "none";
  }
}

// FETCH DLQ JOBS
async function fetchDlqJobs() {
  const params = new URLSearchParams();
  // Always tenant-scoped (Option A)
  params.append("tenantId", TENANT_ID);

  try {
    const res = await fetch(`${API_BASE}/api/dlq?${params.toString()}`, {
      method: "GET",
      headers: headers()
    });

    if (!res.ok) {
      console.warn("Failed to fetch DLQ jobs", res.status);
      return;
    }

    const list = await res.json();
    renderDlqJobs(list || []);
  } catch (err) {
    console.error("fetchDlqJobs error", err);
  }
}

function renderDlqJobs(list) {
  jobsTableBody.innerHTML = "";

  if (!list.length) {
    jobsEmpty.style.display = "block";
    return;
  }
  jobsEmpty.style.display = "none";

  list.forEach(dlq => {
    const tr = document.createElement("tr");
    const moved = dlq.movedToDlqAt || "-";
    const err = dlq.errorMessage ? dlq.errorMessage.slice(0, 40) + "…" : "-";

    tr.innerHTML = `
      <td><code>${dlq.id}</code></td>
      <td>${dlq.jobId || "-"}</td>
      <td>${dlq.tenantId || "-"}</td>
      <td>${moved}</td>
      <td>${err}</td>
      <td><button class="ghost-btn dlq-view-btn" data-id="${dlq.id}">View</button></td>
    `;
    jobsTableBody.appendChild(tr);
  });

  document.querySelectorAll(".dlq-view-btn").forEach(btn => {
    btn.onclick = () => {
      const id = btn.dataset.id;
      if (!id) return;
      currentDetailJobId = id;
      currentDetailIsDlq = true;
      fetchDlqDetail(id);
    };
  });
}

// FETCH SINGLE DLQ JOB
async function fetchDlqDetail(id) {
  try {
    const res = await fetch(`${API_BASE}/api/dlq/${encodeURIComponent(id)}`, {
      method: "GET",
      headers: headers()
    });

    if (!res.ok) {
      detailContent.textContent = `Failed to load DLQ job: ${res.status}`;
      return;
    }

    const job = await res.json();
    showDlqJobDetail(job);
  } catch (err) {
    console.error("fetchDlqDetail error", err);
    detailContent.textContent = "Network error while loading DLQ job.";
  }
}

function showDlqJobDetail(dlq) {
  const lines = [];
  lines.push(`DLQ ID: ${dlq.id}`);
  lines.push(`Original Job ID: ${dlq.jobId || "-"}`);
  lines.push(`Tenant: ${dlq.tenantId || "-"}`);
  lines.push(`Idempotency Key: ${dlq.idempotencyKey || "-"}`);
  lines.push(`Created: ${dlq.createdAt || "-"}`);
  lines.push(`Moved To DLQ: ${dlq.movedToDlqAt || "-"}`);

  lines.push("");
  lines.push("Request Payload:");
  lines.push(dlq.requestPayload || "-");

  if (dlq.errorMessage) {
    lines.push("");
    lines.push("Error:");
    lines.push(dlq.errorMessage);
  }

  detailContent.textContent = lines.join("\n");

  // no retry for DLQ
  retryBtn.style.display = "none";

  copyJobIdBtn.disabled = !dlq.jobId;
  copyJobIdBtn.onclick = () => {
    if (!dlq.jobId) return;
    navigator.clipboard.writeText(dlq.jobId).catch(console.error);
  };
}

// RETRY (only active jobs)
retryBtn.onclick = async () => {
  if (!currentDetailJobId || currentDetailIsDlq) return;
  if (!confirm("Retry this job?")) return;

  try {
    const res = await fetch(
      `${API_BASE}/api/jobs/${encodeURIComponent(currentDetailJobId)}/retry`,
      {
        method: "POST",
        headers: headers()
      }
    );

    if (!res.ok) {
      const t = await res.text();
      alert(`Retry failed: ${res.status} ${t}`);
      return;
    }

    const data = await res.json();
    alert(`Retry triggered for job: ${data.jobId}`);
    fetchList();
    fetchActiveJobDetail(data.jobId);
  } catch (err) {
    console.error("retry error", err);
    alert("Network error while retrying job.");
  }
};

// CLOSE DETAIL
closeDetail.onclick = () => {
  currentDetailJobId = null;
  currentDetailIsDlq = false;
  detailContent.textContent = "Select a job";
  retryBtn.style.display = "none";
  copyJobIdBtn.disabled = true;
};
