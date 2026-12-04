let items = [];
let currentRole = "Student";
let newImageData = "";
function isLettersOnly(v){ return /^[A-Za-z ]+$/.test(v); }
function isNumbersOnly(v){ return /^[0-9]+$/.test(v); }
document.getElementById("newImage").addEventListener("change", function(e) {
  let file = e.target.files[0];
  if (!file) { newImageData = ""; return; }
  if (!file.type.startsWith("image/")) { alert("Pick an image file only."); e.target.value = ""; newImageData = ""; return; }
  if (file.size > 2 * 1024 * 1024) { alert("Image too big. Max 2MB."); e.target.value = ""; newImageData = ""; return; }
  let reader = new FileReader();
  reader.onload = function(ev) { newImageData = ev.target.result; };
  reader.readAsDataURL(file);
});
document.getElementById("name").addEventListener("input", function(e){ e.target.value = e.target.value.replace(/[^A-Za-z ]/g, ""); });
document.getElementById("studentId").addEventListener("input", function(e){ e.target.value = e.target.value.replace(/[^0-9]/g, ""); });
document.getElementById("newName").addEventListener("input", function(e){ e.target.value = e.target.value.replace(/[^A-Za-z ]/g, ""); });
function saveSession(role, name, id){
  try{
    sessionStorage.setItem("mda_logged_in", "1");
    sessionStorage.setItem("mda_role", role);
    sessionStorage.setItem("mda_name", name);
    sessionStorage.setItem("mda_id", id);
  }catch(e){}
}
function clearSession(){
  try{ sessionStorage.removeItem("mda_logged_in"); sessionStorage.removeItem("mda_role"); sessionStorage.removeItem("mda_name"); sessionStorage.removeItem("mda_id"); }catch(e){}
}
function showApp(role, name, id){
  currentRole = role;
  document.getElementById("loginView").style.display = "none";
  document.getElementById("appView").style.display = "block";
  document.getElementById("userLabel").textContent = role + " - " + name + " (" + id + ")";
  document.getElementById("addBtn").style.display = role === "Employee" ? "inline-block" : "none";
  document.getElementById("addBox").style.display = "none";
  fetchItems();
}
function restoreSession(){
  try{
    if(sessionStorage.getItem("mda_logged_in") !== "1") return;
    let role = sessionStorage.getItem("mda_role") || "Student";
    let name = sessionStorage.getItem("mda_name") || "";
    let id = sessionStorage.getItem("mda_id") || "";
    if(!name || !id) return;
    showApp(role, name, id);
  }catch(e){}
}
async function fetchItems() {
  try {
    let res = await fetch("/api/items");
    if (!res.ok) throw new Error("API fail");
    items = await res.json();
  } catch (e) {
    if (items.length === 0) {
      items = [
        { id: 1, name: "Aquaflask", category: "Personal Belongings", desc: "Blue bottle with name tag Mike", date: "2026-11-18", time: "10:30", location: "Room 201, near door", claimed: false, claimedBy: "", photo: "AQUAFLASK", imageData: "AQUAFLASK" },
        { id: 2, name: "Scientific Calculator", category: "Electronics", desc: "Black Casio near JHS building", date: "2026-11-19", time: "14:15", location: "JHS building", claimed: true, claimedBy: "Juan", photo: "CALCULATOR", imageData: "CALCULATOR" }
      ];
    }
  }
  render();
}
function isFutureDate(d) {
  if (!d) return false;
  let today = new Date(); today.setHours(0,0,0,0);
  let picked = new Date(d); picked.setHours(0,0,0,0);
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
      try { j = await res.json(); } catch(e) {}
      alert(j.error || "Invalid login");
      return;
    }
  } catch(e) {}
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
  let b = document.getElementById("addBox");
  b.style.display = b.style.display === "block" ? "none" : "block";
}
async function addItem() {
  if (currentRole !== "Employee") { alert("Only Employee can add item."); return; }
  let name = document.getElementById("newName").value.trim();
  let cat = document.getElementById("newCat").value;
  let desc = document.getElementById("newDesc").value.trim();
  let date = document.getElementById("newDate").value;
  let time = document.getElementById("newTime") ? document.getElementById("newTime").value : "";
  let location = document.getElementById("newLocation") ? document.getElementById("newLocation").value.trim() : "";
  if (!name || !desc || !date) { alert("Fill all fields"); return; }
  if (!isLettersOnly(name)) { alert("Item Name can't have numbers."); return; }
  if (isFutureDate(date)) { alert("Date Found cannot be in the future."); return; }
  let payload = { role: currentRole, name: name, category: cat, desc: desc, date: date, time: time, location: location, claimedBy: "", imageData: newImageData || name.toUpperCase() };
  try {
    let res = await fetch("/api/add", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    if (res.status === 400 || res.status === 403) {
      let j = {};
      try { j = await res.json(); } catch(e) {}
      alert(j.error || "Add failed");
      return;
    }
    if (!res.ok) throw new Error("Add failed");
  } catch (e) {
    if (e instanceof TypeError) {
      items.unshift({ id: Date.now(), name: name, category: cat, desc: desc, date: date, time: time, location: location, claimed: false, claimedBy: "", photo: newImageData || name.toUpperCase(), imageData: newImageData || name.toUpperCase() });
    } else if (e.message === "Add failed") {
      return;
    } else {
      return;
    }
  }
  document.getElementById("newName").value = "";
  document.getElementById("newDesc").value = "";
  document.getElementById("newDate").value = "";
  if (document.getElementById("newTime")) document.getElementById("newTime").value = "";
  if (document.getElementById("newLocation")) document.getElementById("newLocation").value = "";
  document.getElementById("newImage").value = "";
  newImageData = "";
  document.getElementById("addBox").style.display = "none";
  await fetchItems();
}
async function claimItem(id) {
  let claimer = "";
  try { claimer = sessionStorage.getItem("mda_name") || ""; } catch(e) {}
  try { await fetch("/api/claim", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ id: id, claimedBy: claimer }) }); } catch (e) {}
  let it = items.find(x => x.id === id);
  if (it) { it.claimed = true; it.claimedBy = claimer; }
  render();
  fetchItems();
}
function rowHTML(it) {
  let photoVal = it.imageData || it.photo || "";
  let photoHTML = photoVal && photoVal.startsWith("data:image") ? '<img src="' + photoVal + '" style="width:86px;height:86px;object-fit:cover;border:1px solid #999">' : '<div class="photo">PHOTO<b>' + photoVal + '</b>Proof</div>';
  let badge = it.claimed ? '<span class="badge claimed">CLAIMED</span>' : '<span class="badge">UNCLAIMED</span>';
  let action = it.claimed ? '<span style="color:#777">Claimed</span>' : '<button class="claim-btn" onclick="claimItem(' + it.id + ')">Claim</button>';
  let timeVal = it.time || it.timeObserved || it.timeFound || "";
  let locVal = it.location || it.exactLocation || "";
  let claimedByVal = it.claimedBy || (it.claimed ? "" : "Not yet claimed");
  return '<tr><td>' + photoHTML + '</td><td><b>' + it.name + '</b></td><td>' + it.category + '</td><td>' + it.desc + '</td><td>' + it.date + '</td><td>' + timeVal + '</td><td>' + locVal + '</td><td>' + claimedByVal + '</td><td>' + badge + '</td><td>' + action + '</td></tr>';
}
function render() {
  let q = document.getElementById("search").value.toLowerCase();
  let cat = document.getElementById("filterCat").value;
  let filtered = items.filter(it => {
    let okQ = !q || (it.name.toLowerCase().includes(q) || (it.desc || "").toLowerCase().includes(q) || (it.location || "").toLowerCase().includes(q));
    let okC = !cat || it.category === cat;
    return okQ && okC;
  });
  let unclaimed = filtered.filter(x => !x.claimed).sort((a, b) => b.date.localeCompare(a.date));
  let claimed = filtered.filter(x => x.claimed).sort((a, b) => b.date.localeCompare(a.date));
  document.getElementById("unclaimedBody").innerHTML = unclaimed.length ? unclaimed.map(rowHTML).join("") : '<tr><td colspan="10">No unclaimed items.</td></tr>';
  document.getElementById("claimedBody").innerHTML = claimed.length ? claimed.map(rowHTML).join("") : '<tr><td colspan="10">No claimed items yet. History will show here.</td></tr>';
}
restoreSession();
