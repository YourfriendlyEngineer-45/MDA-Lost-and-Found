let items = [];
let currentRole = "Student";
let newImageData = "";

function isLettersOnly(value) { return /^[A-Za-z ]+$/.test(value); }
function isNumbersOnly(value) { return /^[0-9]+$/.test(value); }
function escapeHTML(value) {
  return String(value == null ? "" : value).replace(/[&<>"']/g, ch => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"
  })[ch]);
}

// Accept familiar 12-hour times in the form "1:30 PM" (or "1 PM"),
// and convert them to the 24-hour value expected by the existing API.
function parseTimeInput(value) {
  if (!value) return "";
  let match = value.trim().match(/^(1[0-2]|0?[1-9])(?::([0-5][0-9]))?\s*([ap])\.?m\.?$/i);
  if (!match) return null;
  let hour = Number(match[1]) % 12;
  if (match[3].toLowerCase() === "p") hour += 12;
  return String(hour).padStart(2, "0") + ":" + (match[2] || "00");
}
function displayTime(value) {
  if (!value) return "";
  let match = String(value).trim().match(/^([01]?[0-9]|2[0-3]):([0-5][0-9])$/);
  if (match) {
    let hour = Number(match[1]);
    let suffix = hour >= 12 ? "PM" : "AM";
    hour = hour % 12 || 12;
    return hour + ":" + match[2] + " " + suffix;
  }
  return String(value);
}

const timeInput = document.getElementById("newTime");
timeInput.type = "text";
timeInput.placeholder = "e.g. 1:30 PM";

document.getElementById("newImage").addEventListener("change", function(e) {
  let file = e.target.files[0];
  if (!file) { newImageData = ""; return; }
  if (!file.type.startsWith("image/")) { alert("Pick an image file only."); e.target.value = ""; newImageData = ""; return; }
  if (file.size > 2 * 1024 * 1024) { alert("Image too big. Max 2MB."); e.target.value = ""; newImageData = ""; return; }
  let reader = new FileReader();
  reader.onload = function(ev) { newImageData = ev.target.result; };
  reader.readAsDataURL(file);
});
document.getElementById("name").addEventListener("input", function(e) { e.target.value = e.target.value.replace(/[^A-Za-z ]/g, ""); });
document.getElementById("studentId").addEventListener("input", function(e) { e.target.value = e.target.value.replace(/[^0-9]/g, ""); });
document.getElementById("newName").addEventListener("input", function(e) { e.target.value = e.target.value.replace(/[^A-Za-z ]/g, ""); });

function saveSession(role, name, id) {
  try {
    sessionStorage.setItem("mda_logged_in", "1");
    sessionStorage.setItem("mda_role", role);
    sessionStorage.setItem("mda_name", name);
    sessionStorage.setItem("mda_id", id);
  } catch (e) { }
}
function clearSession() {
  try {
    sessionStorage.removeItem("mda_logged_in");
    sessionStorage.removeItem("mda_role");
    sessionStorage.removeItem("mda_name");
    sessionStorage.removeItem("mda_id");
  } catch (e) { }
}
function showApp(role, name, id) {
  currentRole = role;
  document.getElementById("loginView").style.display = "none";
  document.getElementById("appView").style.display = "block";
  document.getElementById("userLabel").textContent = role + " - " + name + " (" + id + ")";
  document.getElementById("addBtn").style.display = role === "Employee" ? "inline-block" : "none";
  document.getElementById("addBox").style.display = "none";
  fetchItems();
}
function restoreSession() {
  try {
    if (sessionStorage.getItem("mda_logged_in") !== "1") return;
    let role = sessionStorage.getItem("mda_role") || "Student";
    let name = sessionStorage.getItem("mda_name") || "";
    let id = sessionStorage.getItem("mda_id") || "";
    if (!name || !id) return;
    showApp(role, name, id);
  } catch (e) { }
}
async function fetchItems() {
  try {
    let res = await fetch("/api/items");
    if (!res.ok) throw new Error("API fail");
    items = await res.json();
  } catch (e) {
    if (items.length === 0) {
      items = [
        { id: 1, name: "Aquaflask", category: "Personal Belongings", desc: "Blue bottle with name tag Mike", date: "2026-11-18", time: "10:30", location: "Room 201, near door", claimed: false, claimedBy: "", photo: "AQUAFLASK" },
        { id: 2, name: "Scientific Calculator", category: "Electronics", desc: "Black Casio near JHS building", date: "2026-11-19", time: "14:15", location: "JHS building", claimed: true, claimedBy: "Juan", photo: "CALCULATOR" }
      ];
    }
  }
  render();
}
function isFutureDate(d) {
  if (!d) return false;
  let today = new Date(); today.setHours(0, 0, 0, 0);
  let picked = new Date(d); picked.setHours(0, 0, 0, 0);
  return picked > today;
}
async function login() {
  let n = document.getElementById("name").value.trim();
  let id = document.getElementById("studentId").value.trim();
  if (!n || !id) { alert("Enter Name and ID"); return; }
  if (!isLettersOnly(n)) { alert("Name can't have numbers."); return; }
  if (!isNumbersOnly(id)) { alert("ID can't have letters."); return; }
  let role = document.getElementById("role").value;
  try {
    let res = await fetch("/api/login", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ name: n, id: id, role: role }) });
    if (res.status === 400 || res.status === 403) {
      let j = {};
      try { j = await res.json(); } catch (e) { }
      alert(j.error || "Invalid login");
      return;
    }
  } catch (e) { }
  saveSession(role, n, id);
  showApp(role, n, id);
}
function logout() {
  clearSession();
  document.getElementById("loginView").style.display = "block";
  document.getElementById("appView").style.display = "none";
}
function clearLogin() {
  document.getElementById("name").value = "";
  document.getElementById("studentId").value = "";
}
function toggleAdd() {
  if (currentRole !== "Employee") { alert("Only Employee can add item."); return; }
  let box = document.getElementById("addBox");
  box.style.display = box.style.display === "block" ? "none" : "block";
}
async function addItem() {
  if (currentRole !== "Employee") { alert("Only Employee can add item."); return; }
  let name = document.getElementById("newName").value.trim();
  let category = document.getElementById("newCat").value;
  let desc = document.getElementById("newDesc").value.trim();
  let date = document.getElementById("newDate").value;
  let time = parseTimeInput(document.getElementById("newTime").value.trim());
  let location = document.getElementById("newLocation").value.trim();
  if (!name || !desc || !date) { alert("Fill all required fields"); return; }
  if (!isLettersOnly(name)) { alert("Item Name can't have numbers."); return; }
  if (isFutureDate(date)) { alert("Date Found cannot be in the future."); return; }
  if (time === null) { alert("Enter time like 1:30 PM or 1 PM."); return; }
  let payload = { role: currentRole, name: name, category: category, desc: desc, date: date, time: time, location: location, imageData: newImageData || name.toUpperCase() };
  try {
    let res = await fetch("/api/add", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    if (res.status === 400 || res.status === 403) {
      let j = {};
      try { j = await res.json(); } catch (e) { }
      alert(j.error || "Add failed");
      return;
    }
    if (!res.ok) throw new Error("Add failed");
  } catch (e) {
    if (e instanceof TypeError) {
      items.unshift({ id: Date.now(), name: name, category: category, desc: desc, date: date, time: time, location: location, claimed: false, claimedBy: "", photo: newImageData || name.toUpperCase() });
    } else {
      alert("Unable to save item. Please try again.");
      return;
    }
  }
  document.getElementById("newName").value = "";
  document.getElementById("newDesc").value = "";
  document.getElementById("newDate").value = "";
  document.getElementById("newTime").value = "";
  document.getElementById("newLocation").value = "";
  document.getElementById("newImage").value = "";
  newImageData = "";
  document.getElementById("addBox").style.display = "none";
  await fetchItems();
}
async function claimItem(id) {
  let claimantName = window.prompt("Enter the full name of the person claiming this item:");
  if (claimantName === null) return;
  claimantName = claimantName.trim();
  if (!isLettersOnly(claimantName)) { alert("Enter a valid name using letters and spaces only."); return; }
  let claimantRole = window.prompt("Enter Student or Employee for verification:");
  if (claimantRole === null) return;
  claimantRole = claimantRole.trim();
  if (claimantRole.toLowerCase() === "student") claimantRole = "Student";
  if (claimantRole.toLowerCase() === "employee") claimantRole = "Employee";
  if (claimantRole !== "Student" && claimantRole !== "Employee") { alert("Enter Student or Employee."); return; }
  let claimantId = window.prompt("Enter the claimant's Student/Employee ID for verification:");
  if (claimantId === null) return;
  claimantId = claimantId.trim();
  if (!isNumbersOnly(claimantId)) { alert("Enter a valid numeric Student/Employee ID."); return; }
  try {
    let res = await fetch("/api/claim", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ id: id, claimedBy: claimantName, claimantRole: claimantRole, claimantId: claimantId })
    });
    if (!res.ok) {
      let data = {};
      try { data = await res.json(); } catch (e) { }
      alert(data.error || "Unable to record the claim.");
      return;
    }
    await fetchItems();
  } catch (e) {
    alert("Unable to reach the server. The claim was not recorded.");
  }
}
function rowHTML(it) {
  let photoVal = it.imageData || it.photo || "";
  let photoHTML = photoVal && photoVal.startsWith("data:image")
    ? '<img src="' + photoVal + '" alt="Item photo">'
    : '<div class="photo">PHOTO<b>' + escapeHTML(photoVal) + '</b>Proof</div>';
  let badge = it.claimed ? '<span class="badge claimed">CLAIMED</span>' : '<span class="badge">UNCLAIMED</span>';
  let action = it.claimed ? '<span style="color:#777">Claimed</span>' : '<button class="claim-btn" onclick="claimItem(' + Number(it.id) + ')">Claim</button>';
  let timeVal = displayTime(it.time || it.timeObserved || it.timeFound || "");
  let locVal = it.location || it.exactLocation || "";
  let claimedByVal = it.claimedBy ? it.claimedBy + (it.claimantRole ? " (" + it.claimantRole + ")" : "") : (it.claimed ? "Not recorded" : "Not yet claimed");
  return '<tr><td>' + photoHTML + '</td><td><b>' + escapeHTML(it.name) + '</b></td><td>' + escapeHTML(it.category) + '</td><td>' + escapeHTML(it.desc || it.description) + '</td><td>' + escapeHTML(it.date || it.dateFound) + '</td><td>' + escapeHTML(timeVal) + '</td><td>' + escapeHTML(locVal) + '</td><td>' + escapeHTML(claimedByVal) + '</td><td>' + badge + '</td><td>' + action + '</td></tr>';
}
function render() {
  let q = document.getElementById("search").value.toLowerCase();
  let cat = document.getElementById("filterCat").value;
  let filtered = items.filter(it => {
    let searchable = [it.name, it.desc, it.description, it.location, it.exactLocation].map(v => (v || "").toLowerCase()).join(" ");
    return (!q || searchable.includes(q)) && (!cat || it.category === cat);
  });
  let unclaimed = filtered.filter(x => !x.claimed).sort((a, b) => (b.date || b.dateFound || "").localeCompare(a.date || a.dateFound || ""));
  let claimed = filtered.filter(x => x.claimed).sort((a, b) => (b.date || b.dateFound || "").localeCompare(a.date || a.dateFound || ""));
  document.getElementById("unclaimedBody").innerHTML = unclaimed.length ? unclaimed.map(rowHTML).join("") : '<tr><td colspan="10">No unclaimed items.</td></tr>';
  document.getElementById("claimedBody").innerHTML = claimed.length ? claimed.map(rowHTML).join("") : '<tr><td colspan="10">No claimed items yet. History will show here.</td></tr>';
}
restoreSession();
