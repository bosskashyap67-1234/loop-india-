import { initializeApp } from "https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signOut,
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js";
import {
  addDoc,
  collection,
  collectionGroup,
  deleteDoc,
  doc,
  getDocs,
  initializeFirestore,
  limit,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js";

// Configure your Web App Firebase config from Firebase Console before deploying
const firebaseConfig = window.LOOP_FIREBASE_CONFIG || {
  apiKey: "REPLACE_WITH_WEB_API_KEY",
  authDomain: "gen-lang-client-0866749768.firebaseapp.com",
  projectId: "gen-lang-client-0866749768",
  storageBucket: "gen-lang-client-0866749768.firebasestorage.app",
};

const DATABASE_ID = "ai-studio-android-loopindi-be618389-9ea4-4a6f-a7e0-159ce5aad30f";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = initializeFirestore(app, {}, DATABASE_ID);
const provider = new GoogleAuthProvider();

const authGate = document.getElementById("authGate");
const adminShell = document.getElementById("adminShell");
const authError = document.getElementById("authError");
const adminUserBadge = document.getElementById("adminUserBadge");
const signInBtn = document.getElementById("signInBtn");
const signOutBtn = document.getElementById("signOutBtn");
const statusToast = document.getElementById("statusToast");

let currentAdminUid = null;

function showToast(msg) {
  statusToast.textContent = msg;
  statusToast.classList.remove("hidden");
  setTimeout(() => statusToast.classList.add("hidden"), 4000);
}

function clearElement(el) {
  while (el.firstChild) el.removeChild(el.firstChild);
}

function makeTextEl(tag, text, className = "") {
  const el = document.createElement(tag);
  el.textContent = text;
  if (className) el.className = className;
  return el;
}

function makeButton(label, cls, onClick) {
  const btn = document.createElement("button");
  btn.type = "button";
  btn.className = `btn ${cls}`;
  btn.textContent = label;
  btn.addEventListener("click", onClick);
  return btn;
}

async function logAdminAction(action, targetPath) {
  if (!currentAdminUid) return;
  await addDoc(collection(db, "adminActivityLogs"), {
    adminUid: currentAdminUid,
    action,
    targetPath,
    createdAt: serverTimestamp(),
  });
}

signInBtn.addEventListener("click", async () => {
  authError.classList.add("hidden");
  try {
    await signInWithPopup(auth, provider);
  } catch (err) {
    authError.textContent = err?.message || "Sign-in failed. Check Web API key in firebaseConfig.";
    authError.classList.remove("hidden");
  }
});

signOutBtn.addEventListener("click", () => signOut(auth));

document.getElementById("navTabs").addEventListener("click", (e) => {
  const btn = e.target.closest("button[data-tab]");
  if (!btn) return;
  document.querySelectorAll(".nav-item").forEach((n) => n.classList.remove("active"));
  document.querySelectorAll(".tab-panel").forEach((p) => p.classList.remove("active"));
  btn.classList.add("active");
  document.getElementById(`tab-${btn.dataset.tab}`)?.classList.add("active");
});

onAuthStateChanged(auth, async (user) => {
  if (!user) {
    currentAdminUid = null;
    authGate.classList.remove("hidden");
    adminShell.classList.add("hidden");
    signInBtn.classList.remove("hidden");
    signOutBtn.classList.add("hidden");
    adminUserBadge.classList.add("hidden");
    return;
  }

  const tokenResult = await user.getIdTokenResult();
  if (tokenResult.claims?.admin !== true) {
    currentAdminUid = null;
    authError.textContent = "Access Denied: Signed-in account does not hold the server admin custom claim.";
    authError.classList.remove("hidden");
    await signOut(auth);
    return;
  }

  currentAdminUid = user.uid;
  adminUserBadge.textContent = `Admin: ${user.email || user.uid}`;
  adminUserBadge.classList.remove("hidden");
  signInBtn.classList.add("hidden");
  signOutBtn.classList.remove("hidden");
  authGate.classList.add("hidden");
  adminShell.classList.remove("hidden");
  await refreshAll();
});

async function refreshAll() {
  await Promise.all([
    loadOverviewAndUsers(),
    loadVerifications(),
    loadMonetization(),
    loadContent(),
    loadReports(),
    loadRecharges(),
    loadTickets(),
    loadFaqs(),
    loadSettings(),
    loadLogs(),
  ]);
}

async function loadOverviewAndUsers() {
  const [usersSnap, videosSnap, reportsSnap, subsSnap] = await Promise.all([
    getDocs(query(collection(db, "users"), limit(50))),
    getDocs(query(collection(db, "videos"), limit(50))),
    getDocs(query(collection(db, "reports"), limit(50))),
    getDocs(query(collectionGroup(db, "subscriptions"), limit(50))),
  ]);

  const statsGrid = document.getElementById("statsGrid");
  clearElement(statsGrid);
  const metrics = [
    ["Registered Users (Sample)", String(usersSnap.size)],
    ["Public/Catalog Videos", String(videosSnap.size)],
    ["Open Reports", String(reportsSnap.docs.filter((d) => d.data().status === "submitted").length)],
    ["Subscriptions Loaded", String(subsSnap.size)],
  ];
  metrics.forEach(([label, val]) => {
    const box = document.createElement("div");
    box.className = "stat-box";
    box.append(makeTextEl("div", val, "stat-value"), makeTextEl("div", label, "stat-label"));
    statsGrid.appendChild(box);
  });

  const usersTable = document.getElementById("usersTable");
  clearElement(usersTable);
  usersSnap.forEach((uDoc) => {
    const u = uDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    const info = document.createElement("div");
    info.append(
      makeTextEl("strong", `${u.displayName || "User"} (@${u.username || uDoc.id})`),
      makeTextEl(
        "div",
        `Role: ${u.accountRole} • Followers: ${u.followersCount ?? 0} • Verified: ${Boolean(u.verifiedCreator)} • Monetized: ${Boolean(u.monetizedCreator)}`,
        "item-meta"
      )
    );
    const actions = document.createElement("div");
    actions.className = "row-actions";
    actions.appendChild(
      makeButton(u.verifiedCreator ? "Revoke Verified" : "Grant Verified", "btn-secondary", async () => {
        await updateDoc(uDoc.ref, { verifiedCreator: !u.verifiedCreator, updatedAt: serverTimestamp() });
        await logAdminAction("toggle_verified", uDoc.ref.path);
        showToast("Updated creator verification badge.");
        await loadOverviewAndUsers();
      })
    );
    row.append(info, actions);
    usersTable.appendChild(row);
  });
}

async function loadVerifications() {
  const container = document.getElementById("verificationsList");
  clearElement(container);
  const snap = await getDocs(query(collectionGroup(db, "creatorVerifications"), limit(50)));
  snap.forEach((vDoc) => {
    const v = vDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    const info = document.createElement("div");
    info.append(
      makeTextEl("strong", `${v.legalName} (@${v.handle}) — ${v.status}`),
      makeTextEl("div", `Category: ${v.category} • ID Ref: ${v.idDocumentRef}`, "item-meta")
    );
    const actions = document.createElement("div");
    actions.className = "row-actions";
    if (v.status === "pending_review") {
      actions.append(
        makeButton("Approve", "btn-success", async () => {
          await updateDoc(vDoc.ref, { status: "approved", updatedAt: serverTimestamp() });
          await updateDoc(doc(db, "users", v.userId), { verifiedCreator: true, updatedAt: serverTimestamp() });
          await logAdminAction("approve_verification", vDoc.ref.path);
          showToast("Creator verification approved.");
          await loadVerifications();
        }),
        makeButton("Reject", "btn-danger", async () => {
          await updateDoc(vDoc.ref, { status: "rejected", updatedAt: serverTimestamp() });
          await logAdminAction("reject_verification", vDoc.ref.path);
          showToast("Verification rejected.");
          await loadVerifications();
        })
      );
    }
    row.append(info, actions);
    container.appendChild(row);
  });
}

async function loadMonetization() {
  const container = document.getElementById("monetizationList");
  clearElement(container);
  const snap = await getDocs(query(collectionGroup(db, "monetizationApplications"), limit(50)));
  snap.forEach((mDoc) => {
    const m = mDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    const info = document.createElement("div");
    info.append(
      makeTextEl("strong", `${m.channelName} — ${m.status}`),
      makeTextEl(
        "div",
        `Followers: ${m.followersAtSubmission} • Fee ₹${m.applicationFeeInr} • Share ${m.platformSharePercent}%/${m.creatorSharePercent}%`,
        "item-meta"
      )
    );
    const actions = document.createElement("div");
    actions.className = "row-actions";
    if (m.status === "pending_review") {
      actions.append(
        makeButton("Approve Monetization", "btn-success", async () => {
          await updateDoc(mDoc.ref, { status: "approved", updatedAt: serverTimestamp() });
          await updateDoc(doc(db, "users", m.userId), { monetizedCreator: true, updatedAt: serverTimestamp() });
          await logAdminAction("approve_monetization", mDoc.ref.path);
          showToast("Creator monetization enabled.");
          await loadMonetization();
        }),
        makeButton("Reject", "btn-danger", async () => {
          await updateDoc(mDoc.ref, { status: "rejected", updatedAt: serverTimestamp() });
          await logAdminAction("reject_monetization", mDoc.ref.path);
          showToast("Monetization rejected.");
          await loadMonetization();
        })
      );
    }
    row.append(info, actions);
    container.appendChild(row);
  });
}

async function loadContent() {
  const vList = document.getElementById("videosList");
  const aList = document.getElementById("audioList");
  clearElement(vList);
  clearElement(aList);

  const vSnap = await getDocs(query(collection(db, "videos"), limit(30)));
  vSnap.forEach((vDoc) => {
    const v = vDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    const info = document.createElement("div");
    info.append(
      makeTextEl("strong", `${v.caption || "Untitled"} (@${v.creatorUsername})`),
      makeTextEl("div", `${v.category} • ${v.viewsCount} views • ${v.visibility}`, "item-meta")
    );
    const actions = document.createElement("div");
    actions.className = "row-actions";
    actions.appendChild(
      makeButton("Remove Video", "btn-danger", async () => {
        await deleteDoc(vDoc.ref);
        await logAdminAction("delete_video", vDoc.ref.path);
        showToast("Video removed.");
        await loadContent();
      })
    );
    row.append(info, actions);
    vList.appendChild(row);
  });

  const aSnap = await getDocs(query(collection(db, "audioLibrary"), limit(30)));
  aSnap.forEach((aDoc) => {
    const a = aDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    const info = document.createElement("div");
    info.append(
      makeTextEl("strong", `${a.title} — ${a.artistName}`),
      makeTextEl("div", `Status: ${a.copyrightStatus} • Original: ${Boolean(a.originalSound)}`, "item-meta")
    );
    const actions = document.createElement("div");
    actions.className = "row-actions";
    actions.appendChild(
      makeButton("Mark Copyright Removed", "btn-danger", async () => {
        await updateDoc(aDoc.ref, { copyrightStatus: "removed" });
        await logAdminAction("remove_audio_copyright", aDoc.ref.path);
        showToast("Audio marked copyright removed.");
        await loadContent();
      })
    );
    row.append(info, actions);
    aList.appendChild(row);
  });
}

async function loadReports() {
  const container = document.getElementById("reportsList");
  clearElement(container);
  const snap = await getDocs(query(collection(db, "reports"), limit(50)));
  snap.forEach((rDoc) => {
    const r = rDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    const info = document.createElement("div");
    info.append(
      makeTextEl("strong", `[${r.targetType}] ${r.targetId} — ${r.status}`),
      makeTextEl("div", `Reason: ${r.reason} • Reporter: ${r.reporterId}`, "item-meta")
    );
    const actions = document.createElement("div");
    actions.className = "row-actions";
    if (r.status !== "resolved") {
      actions.appendChild(
        makeButton("Resolve Report", "btn-success", async () => {
          await updateDoc(rDoc.ref, { status: "resolved" });
          await logAdminAction("resolve_report", rDoc.ref.path);
          showToast("Report marked resolved.");
          await loadReports();
        })
      );
    }
    row.append(info, actions);
    container.appendChild(row);
  });
}

async function loadRecharges() {
  const container = document.getElementById("rechargesList");
  clearElement(container);
  const snap = await getDocs(query(collectionGroup(db, "rechargeRequests"), limit(50)));
  snap.forEach((rDoc) => {
    const r = rDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    const info = document.createElement("div");
    info.append(
      makeTextEl("strong", `₹${r.amountInr} ${r.operator} • ${r.status}`),
      makeTextEl("div", `Txn: ${r.providerTxnId} • Points: ${r.pointsDeducted}`, "item-meta")
    );
    row.appendChild(info);
    container.appendChild(row);
  });
}

async function loadTickets() {
  const container = document.getElementById("ticketsList");
  clearElement(container);
  const snap = await getDocs(query(collection(db, "supportTickets"), limit(50)));
  snap.forEach((tDoc) => {
    const t = tDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    const info = document.createElement("div");
    info.append(
      makeTextEl("strong", `[${t.category}] ${t.subject} — ${t.status}`),
      makeTextEl("div", `@${t.username}: ${t.description}`, "item-meta")
    );
    const actions = document.createElement("div");
    actions.className = "row-actions";
    if (t.status !== "resolved") {
      actions.appendChild(
        makeButton("Mark Resolved", "btn-success", async () => {
          await updateDoc(tDoc.ref, {
            status: "resolved",
            adminReply: "Reviewed and resolved by LOOP INDIA Support.",
            updatedAt: serverTimestamp(),
          });
          await logAdminAction("resolve_ticket", tDoc.ref.path);
          showToast("Ticket marked resolved.");
          await loadTickets();
        })
      );
    }
    row.append(info, actions);
    container.appendChild(row);
  });
}

document.getElementById("faqForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const category = document.getElementById("faqCategory").value.trim();
  const question = document.getElementById("faqQuestion").value.trim();
  const answer = document.getElementById("faqAnswer").value.trim();
  if (!category || !question || !answer) return;
  await addDoc(collection(db, "faqs"), { category, question, answer, language: "en", orderIndex: 0 });
  await logAdminAction("create_faq", "faqs");
  e.target.reset();
  showToast("FAQ published.");
  await loadFaqs();
});

async function loadFaqs() {
  const container = document.getElementById("faqsList");
  clearElement(container);
  const snap = await getDocs(query(collection(db, "faqs"), limit(30)));
  snap.forEach((fDoc) => {
    const f = fDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    const info = document.createElement("div");
    info.append(makeTextEl("strong", `[${f.category}] ${f.question}`), makeTextEl("div", f.answer, "item-meta"));
    const actions = document.createElement("div");
    actions.appendChild(
      makeButton("Delete", "btn-danger", async () => {
        await deleteDoc(fDoc.ref);
        await logAdminAction("delete_faq", fDoc.ref.path);
        await loadFaqs();
      })
    );
    row.append(info, actions);
    container.appendChild(row);
  });
}

async function loadSettings() {
  const snap = await getDocs(query(collection(db, "platformSettings"), limit(1)));
  const data = snap.docs[0]?.data() || {
    minMonetizationFollowers: 10000,
    monetizationFeeInr: 500,
    platformSharePercent: 55,
    dailyCheckInPoints: 25,
    referralBonusPoints: 50,
    maxDailyWatchRewards: 20,
    announcementBanner: "",
  };
  document.getElementById("setMinFollowers").value = data.minMonetizationFollowers;
  document.getElementById("setMonFee").value = data.monetizationFeeInr;
  document.getElementById("setPlatformShare").value = data.platformSharePercent;
  document.getElementById("setCheckInPts").value = data.dailyCheckInPoints;
  document.getElementById("setRefPts").value = data.referralBonusPoints;
  document.getElementById("setMaxWatch").value = data.maxDailyWatchRewards;
  document.getElementById("setBanner").value = data.announcementBanner || "";
}

document.getElementById("settingsForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const pShare = Math.max(51, Math.min(80, Number(document.getElementById("setPlatformShare").value)));
  await setDoc(
    doc(db, "platformSettings", "public"),
    {
      minMonetizationFollowers: Number(document.getElementById("setMinFollowers").value),
      monetizationFeeInr: Number(document.getElementById("setMonFee").value),
      platformSharePercent: pShare,
      creatorSharePercent: 100 - pShare,
      dailyCheckInPoints: Number(document.getElementById("setCheckInPts").value),
      referralBonusPoints: Number(document.getElementById("setRefPts").value),
      maxDailyWatchRewards: Number(document.getElementById("setMaxWatch").value),
      announcementBanner: document.getElementById("setBanner").value.trim(),
      updatedAt: serverTimestamp(),
    },
    { merge: true }
  );
  await logAdminAction("update_platform_settings", "platformSettings/public");
  showToast("Platform settings saved.");
});

async function loadLogs() {
  const container = document.getElementById("logsList");
  clearElement(container);
  const snap = await getDocs(query(collection(db, "adminActivityLogs"), orderBy("createdAt", "desc"), limit(30)));
  snap.forEach((lDoc) => {
    const l = lDoc.data();
    const row = document.createElement("div");
    row.className = "item-row";
    row.append(makeTextEl("strong", l.action), makeTextEl("div", `${l.adminUid} • ${l.targetPath}`, "item-meta"));
    container.appendChild(row);
  });
}
