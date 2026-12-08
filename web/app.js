const $ = s => document.querySelector(s);
let category = "All", current = null;
const me = () => localStorage.getItem("mm-name") || "";
const esc = s => String(s ?? "").replace(/[&<>"]/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]));

// Every request goes to the Java backend (Main.java). POST data is sent form-encoded.
async function api(path, params = {}, post = false) {
  const qs = new URLSearchParams(params).toString();
  const res = post ? await fetch("/api/" + path, {method:"POST", headers:{"Content-Type":"application/x-www-form-urlencoded"}, body:qs})
                   : await fetch("/api/" + path + "?" + qs);
  const data = await res.json();
  if (!res.ok) throw new Error(data.message);   // message from a custom Java exception
  return data;
}
function toast(msg) { const t = $("#toast"); t.textContent = msg; t.classList.add("show"); setTimeout(() => t.classList.remove("show"), 2800); }

function renderTabs() { $("#tabs").innerHTML = ["All","K-pop","F1"].map(c => `<button class="${c===category?"on":""}" data-c="${c}">${c}</button>`).join(""); }
async function loadGroups() {
  const list = await api("groups", {q: $("#search").value, category});
  $("#grid").innerHTML = list.length ? list.map(g => `
    <article class="card"><div class="art">${/\.(png|jpe?g|webp|avif)$/i.test(g.emoji) ? `<img src="images/${g.emoji}" alt="${esc(g.title)}">` : g.emoji}</div>
      <h3>${esc(g.title)}</h3><p class="artist">${esc(g.artist)} · ${esc(g.storeName)}</p>
      <p class="price">RM ${g.pricePerSlot} per slot</p>
      <div class="dots">${g.slots.map(s => `<i class="${s.holder ? (s.waitlist.length ? "w" : "f") : ""}"></i>`).join("")}</div>
      <span class="small">${g.filled}/${g.slots.length} slots filled</span>
      <button class="btn" data-id="${g.id}">Join group order</button></article>`).join("")
    : `<p>No group orders match that search. Try an artist or member name.</p>`;
}
async function openGroup(id) {
  current = await api("group", {id});
  const g = current, name = me();
  $("#modalBody").innerHTML = `<h2>${esc(g.title)}</h2><p class="artist">${esc(g.artist)} · RM ${g.pricePerSlot} per slot</p>
    <label>Your name <input id="myName" value="${esc(name)}"></label>
    ${g.slots.map((s,i) => {
      const mine = name && (s.holder === name || s.waitlist.includes(name));
      const action = mine ? `<button class="btn ghost" data-leave="${i}">Leave</button>`
        : s.holder ? `<button class="btn wait" data-join="${i}">Join waiting list</button>` : `<button class="btn" data-join="${i}">Take slot</button>`;
      return `<div class="row"><div><strong>${esc(s.member)}</strong><br><span class="small">${s.holder ? "Taken by " + esc(s.holder) : "Open"}${s.waitlist.length ? ` · ${s.waitlist.length} waiting` : ""}</span></div>${action}</div>`;
    }).join("")}
    ${g.complete ? `<div class="done">Every slot is filled. One person checks out the full set at ${esc(g.storeName)}.
      <a class="btn" href="${g.storeUrl}" target="_blank" rel="noopener">Open ${esc(g.storeName)}</a></div>` : ""}
    <button class="btn ghost" id="close">Close</button>`;
  if (!$("#modal").open) $("#modal").showModal();
}
async function slotAction(kind, slot) {
  const name = $("#myName").value.trim(); localStorage.setItem("mm-name", name);
  try { toast((await api(kind, {id: current.id, slot, name}, true)).message); await openGroup(current.id); loadGroups(); loadCart(name); }
  catch (e) { toast(e.message); }
}
async function loadCart(name = me()) {
  $("#cartName").value = name;
  if (!name) { $("#cartCount").textContent = ""; $("#cartList").innerHTML = ""; return; }
  try {
    const list = await api("orders", {name});
    const total = list.filter(o => o.holding).reduce((t, o) => t + o.price, 0);
    $("#cartCount").textContent = list.length ? `(${list.length})` : "";
    $("#cartList").innerHTML = list.length ? list.map(o => `<div class="row"><div><strong>${esc(o.artist)} – ${esc(o.member)}</strong><br>
      <span class="small">${esc(o.title)} · RM ${o.price} · ${esc(o.status)}</span></div><div class="actions">
      ${o.ready ? `<a class="btn" href="${o.storeUrl}" target="_blank" rel="noopener">Open ${esc(o.storeName)}</a>` : ""}
      <button class="btn ghost" data-id="${o.id}" data-slot="${o.slot}">${o.holding ? "Leave slot" : "Leave waiting list"}</button></div></div>`).join("")
      + `<p class="total">Total for slots you hold: <strong>RM ${total.toFixed(2)}</strong></p>`
      : "<p>You have no orders yet. Pick a set above and take a slot.</p>";
  } catch (e) { $("#cartList").innerHTML = `<p>${esc(e.message)}</p>`; }
}
async function loadCoords() {
  const cs = await api("coordinators");
  $("#coords").innerHTML = cs.map(c => `<form class="coord" data-id="${c.id}"><h3>${esc(c.name)}</h3><span class="small">${esc(c.city)} · holding ${c.itemsHeld} of ${c.capacity} items</span>
    <input name="buyer" placeholder="Your name" value="${esc(me())}"><input name="item" placeholder="Item and order number">
    <button class="btn">Send items to ${esc(c.name)}</button></form>`).join("");
}
$("#tabs").onclick = e => { if (e.target.dataset.c) { category = e.target.dataset.c; renderTabs(); loadGroups(); } };
$("#search").oninput = loadGroups;
$("#grid").onclick = e => { if (e.target.dataset.id) openGroup(e.target.dataset.id); };
$("#modal").onclick = e => { const d = e.target.dataset;
  if (d.join) slotAction("join", d.join); else if (d.leave) slotAction("leave", d.leave);
  else if (e.target.id === "close" || e.target === $("#modal")) $("#modal").close(); };
$("#coords").onsubmit = async e => { e.preventDefault(); const f = e.target;
  try { const h = await api("hold", {coordinatorId: f.dataset.id, buyer: f.buyer.value, item: f.item.value}, true);
    toast(`Held until ${h.holdUntil}`); localStorage.setItem("mm-name", f.buyer.value); loadCoords(); } catch (err) { toast(err.message); } };
$("#lookup").onsubmit = async e => { e.preventDefault(); const list = await api("holds", {buyer: $("#lookupName").value});
  $("#held").innerHTML = list.length ? list.map(h => `<li>${esc(h.item)} with ${esc(h.coordinator)} (${esc(h.city)}), held until ${h.holdUntil}</li>`).join("")
    : "<li>No items held under that name yet.</li>"; };
$("#aiForm").onsubmit = async e => { e.preventDefault(); $("#aiOut").textContent = "Checking slots…";
  try { $("#aiOut").textContent = (await api("ai", {wish: $("#wish").value}, true)).message; } catch (err) { $("#aiOut").textContent = err.message; } };
$("#cartForm").onsubmit = e => { e.preventDefault(); localStorage.setItem("mm-name", $("#cartName").value.trim()); loadCart($("#cartName").value.trim()); };
$("#cartList").onclick = async e => { const d = e.target.dataset; if (!d.slot) return;
  try { toast((await api("leave", {id: d.id, slot: d.slot, name: $("#cartName").value.trim()}, true)).message); loadCart($("#cartName").value.trim()); loadGroups(); }
  catch (err) { toast(err.message); } };
renderTabs(); loadGroups(); loadCoords(); loadCart();
