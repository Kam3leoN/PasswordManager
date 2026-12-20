const screens = {
  home: `
    <div class="score"><strong>100</strong><div><b>Vault Protected</b><div class="muted">All local credentials and API keys are fully encrypted and secure.</div></div></div>
    <div class="stats"><div class="card"><b>19</b><div class="muted">Passwords</div></div><div class="card"><b>0</b><div class="muted">API Keys</div></div></div>
    <div class="card">Password Generator<div class="muted">Create strong random passwords locally</div></div>
    <div class="card" style="margin-top:0.6rem">Passkeys<div class="muted">Offline FIDO2 / WebAuthn · Android 14+</div></div>
    <p><b>Favorites</b></p>
    <div class="card">GitHub<div class="muted">alex.morgan@example.com</div></div>
  `,
  autofill: `
    <p class="muted">github.com/login</p>
    <div class="card">Username or email<div class="muted">Tap the PasswordManager sheet</div></div>
    <div class="card" style="margin-top:0.6rem">Password<div class="muted">••••••••</div></div>
    <div class="card" style="margin-top:0.6rem"><b>PasswordManager Autofill</b><div class="muted">alex.morgan@example.com · Hardware Keystore</div><p><button class="btn btn-primary" type="button">Unlock and Autofill</button></p></div>
  `,
  generator: `
    <p class="muted">Inline Generator · CSPRNG</p>
    <div class="card"><b>k9#mP4!xQ7@vL2&amp;rN8</b><div class="muted">18 characters · generated offline in RAM</div></div>
    <p><button class="btn" type="button" id="reroll">Re-roll</button></p>
  `,
  keys: `
    <div class="card">github.com · 2FA TOTP<div><b>639 418</b> · 24s</div></div>
    <div class="card" style="margin-top:0.6rem">OpenAI Production<div class="muted">sk-proj-••••••••9a4F</div></div>
    <div class="card" style="margin-top:0.6rem">Stripe Restricted<div class="muted">rk_live_••••••••2c1E</div></div>
  `,
};

const phoneBody = document.getElementById("phoneBody");
const tabs = [...document.querySelectorAll("[data-tab]")];

function renderTab(name) {
  phoneBody.innerHTML = screens[name];
  tabs.forEach((tab) => tab.setAttribute("aria-selected", String(tab.dataset.tab === name)));
}

tabs.forEach((tab) => tab.addEventListener("click", () => renderTab(tab.dataset.tab)));
renderTab("home");

document.querySelectorAll("[data-palette]").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.documentElement.dataset.palette = btn.dataset.palette;
  });
});

document.getElementById("themeBtn").addEventListener("click", () => {
  const root = document.documentElement;
  root.dataset.theme = root.dataset.theme === "dark" ? "light" : "dark";
});

const menuBtn = document.getElementById("menuBtn");
menuBtn.addEventListener("click", () => {
  const links = document.querySelector(".nav-links");
  const open = links.style.display === "flex";
  links.style.display = open ? "none" : "flex";
  links.style.flexDirection = "column";
  menuBtn.setAttribute("aria-expanded", String(!open));
});

const secureToggle = document.getElementById("secureToggle");
secureToggle.addEventListener("click", () => {
  const on = secureToggle.getAttribute("aria-pressed") !== "true";
  secureToggle.setAttribute("aria-pressed", String(on));
  secureToggle.textContent = on ? "FLAG_SECURE on" : "FLAG_SECURE off";
});

function normalizeRecovery(value) {
  const raw = value.toUpperCase().replace(/[^A-Z0-9]/g, "").replace(/^KAMPM/, "");
  const body = raw.slice(0, 16).padEnd(16, "•");
  return `KAMPM-${body.slice(0, 4)}-${body.slice(4, 8)}-${body.slice(8, 12)}-${body.slice(12, 16)}`;
}

const recoveryInput = document.getElementById("recoveryInput");
const recoveryOut = document.getElementById("recoveryOut");
function refreshRecovery() {
  recoveryOut.textContent = normalizeRecovery(recoveryInput.value);
}
recoveryInput.addEventListener("input", refreshRecovery);
document.querySelectorAll("[data-recovery]").forEach((btn) => {
  btn.addEventListener("click", () => {
    recoveryInput.value = {
      spaces: "abcd efgh 1234 5678",
      prefix: "kampm-abcd-efgh-1234-5678",
      raw: "ABCDEFGH12345678",
    }[btn.dataset.recovery];
    refreshRecovery();
  });
});
refreshRecovery();

document.querySelectorAll("[data-faq]").forEach((btn) => {
  if (btn.tagName !== "BUTTON") return;
  btn.addEventListener("click", () => {
    document.querySelectorAll(".faq-filters button").forEach((other) => {
      other.setAttribute("aria-pressed", String(other === btn));
    });
    document.querySelectorAll(".faq details").forEach((item) => {
      item.hidden = btn.dataset.faq !== "all" && item.dataset.faq !== btn.dataset.faq;
    });
  });
});

const qrDialog = document.getElementById("qrDialog");
document.getElementById("qrBtn").addEventListener("click", () => qrDialog.showModal());
document.getElementById("qrBtn2").addEventListener("click", () => qrDialog.showModal());
document.getElementById("qrClose").addEventListener("click", () => qrDialog.close());

document.getElementById("copySha").addEventListener("click", async () => {
  await navigator.clipboard.writeText(document.getElementById("sha").textContent);
  document.getElementById("copySha").textContent = "Copied";
});
