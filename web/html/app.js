// DAILY BREW 화면 로직 (프레임워크 없이 순수 JS)
// API는 모두 같은 주소의 /api/* 로 호출 → Nginx가 order-api로 전달해요.

const $ = (sel) => document.querySelector(sel);
const won = (n) => (n == null ? '-' : n.toLocaleString('ko-KR') + '원');
const clock = (s) => (s ? new Date(s).toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit', second: '2-digit' }) : '-');
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const photo = (id, w = 800) => `https://images.unsplash.com/${id}?auto=format&fit=crop&w=${w}&q=70`;

// ---------- 메뉴 사진·설명 (DB에는 이름·가격만 있어요) ----------
const MENU_META = {
  '아메리카노':     { img: 'photo-1514432324607-a09d9b4aefdd', cat: 'coffee', tag: 'BEST', desc: '고소한 원두의 깔끔한 끝맛. 하루를 여는 기본 한 잔' },
  '카페라떼':       { img: 'photo-1512568400610-62da28bc8a13', cat: 'coffee', tag: 'BEST', desc: '진한 에스프레소와 부드러운 스팀 밀크의 균형' },
  '카라멜마끼아또': { img: 'photo-1461023058943-07fcbe16d735', cat: 'coffee', desc: '바닐라 시럽과 우유 위에 카라멜 드리즐을 얹은 달콤한 한 잔' },
  '콜드브루':       { img: 'photo-1517701550927-30cf4ba1dba5', cat: 'coffee', tag: 'NEW', desc: '찬물로 오래 우려 쓴맛은 줄이고 향은 깊게' },
  '바닐라라떼':     { img: 'photo-1559496417-e7f25cb247f3', cat: 'coffee', desc: '은은한 바닐라 향을 더한 부드러운 라떼' },
  '버터 크루아상':  { img: 'photo-1623334044303-241021148842', cat: 'dessert', desc: '겹겹이 바삭한 결, 커피와 가장 잘 어울리는 빵' },
};
const DEFAULT_META = { img: 'photo-1511920170033-f8396924c348', cat: 'coffee', desc: '오늘의 추천 메뉴' };
const metaOf = (name) => MENU_META[name] || DEFAULT_META;

// ---------- 장애 주입 버튼 ----------
const CHAOS = [
  { path: '/api/chaos/slow?ms=2000',      title: '응답 지연 2초',  watch: 'APM 트랜잭션 p95 지연이 튀어 올라요' },
  { path: '/api/chaos/error?rate=0.5',    title: '에러 50%',       watch: '에러율 그래프와 5xx 로그가 늘어나요' },
  { path: '/api/chaos/db-slow?seconds=2', title: 'DB 지연 2초',    watch: 'APM에서 DB 구간(span)이 길게 보여요' },
  { path: '/api/chaos/cpu?ms=3000',       title: 'CPU 부하 3초',   watch: 'Metricbeat CPU 사용률이 올라가요' },
  { path: 'burst',                        title: '주문 10건 연속', watch: 'Kafka 메시지가 쌓였다가 consumer가 처리해요' },
];

// ---------- 트러블슈팅 기록 ----------
const TROUBLES = [
  { cat: 'Docker', title: 'docker 명령이 엔진에 연결되지 않음',
    symptom: '`docker run` 시 failed to connect to the docker API … dockerDesktopLinuxEngine',
    cause: 'Docker Desktop 엔진이 꺼져 있었음 (재부팅 후 재발)',
    fix: 'Docker Desktop 실행 후 Engine running 확인, 로그인 시 자동 시작 설정, 컨테이너는 --restart unless-stopped',
    lesson: 'docker CLI는 엔진(데몬)에 요청만 보내는 클라이언트예요' },
  { cat: 'MySQL', title: '컨테이너 안 MySQL에 한글이 빈 값으로 저장',
    symptom: "INSERT ('아메리카노') 후 SELECT 하면 이름이 빈 칸",
    cause: '컨테이너 안 mysql 클라이언트가 UTF-8을 모르는 기본 로캘로 실행됨',
    fix: 'docker exec -e LANG=C.UTF-8 … --default-character-set=utf8mb4 로 접속',
    lesson: '입력 경로(터미널 → 컨테이너 → 클라이언트)마다 문자 인코딩이 맞아야 해요' },
  { cat: 'MySQL', title: '조회 결과 한글이 ????? 로 표시',
    symptom: '글자 수만큼 물음표 (아메리카노 → ?????)',
    cause: '저장은 정상, 화면에 보여주는 클라이언트 문자셋 문제',
    fix: 'CHAR_LENGTH(5) / LENGTH(15)로 정상 저장을 증명한 뒤 클라이언트 문자셋 지정',
    lesson: '"저장 문제인지 표시 문제인지"를 증거로 먼저 가르기' },
  { cat: 'Kafka', title: 'Kafka CLI 옵션 인식 실패',
    symptom: 'topoc is not a recognized option + 긴 옵션 목록 출력',
    cause: '--topic 오타',
    fix: '명령어를 복사·붙여넣기로 실행',
    lesson: '긴 에러도 첫 줄에 원인이 있는 경우가 많아요' },
  { cat: 'Git', title: 'git add 시 중첩 저장소 오류',
    symptom: 'cannot add a submodule of a different hash algorithm',
    cause: 'order-app 안에 다른 Git 저장소(case_study_k8s_aws)가 들어 있었음',
    fix: '폴더를 저장소 밖으로 이동',
    lesson: '저장소끼리는 겹치지 않게 나란히 두기' },
  { cat: 'Git', title: '깃 저장소가 아니라는 오류 (Mac)',
    symptom: 'fatal: 깃 저장소가 아닙니다: .git',
    cause: 'clone 대신 폴더를 직접 만들어서 GitHub과 연결되지 않음',
    fix: 'git init → remote add origin → pull → push -u origin main',
    lesson: 'ls -la로 숨김 폴더(.git) 존재부터 확인' },
  { cat: '환경', title: '압축 해제 후 폴더가 한 겹 더 생김',
    symptom: 'order-app/order-app-src/order-api … 처럼 중첩',
    cause: 'Windows 압축 풀기가 zip 이름의 폴더를 자동 생성',
    fix: 'Move-Item order-app-src\\* . 후 zip 삭제 (zip이 커밋되지 않게)',
    lesson: '빌드 도구는 경로 기준으로 동작하니 구조를 먼저 확인' },
  { cat: 'Docker', title: 'docker run 인자 부족',
    symptom: "'docker run' requires at least 1 argument",
    cause: '긴 명령어를 복사하다 이미지명(nginx:1.27)이 잘림',
    fix: '명령어 끝의 이미지명 확인 후 재실행',
    lesson: 'docker run [옵션] 이미지 — 이미지 이름은 필수' },
  { cat: '네트워크', title: '로그인 시 502 Bad Gateway',
    symptom: 'Nginx가 502 HTML을 반환, 화면에 HTML이 그대로 노출',
    cause: 'Nginx 뒤의 order-api(8080)가 실행되지 않음',
    fix: 'curl localhost:8080/actuator/health로 계층별 확인 후 order-api 기동. 화면은 JSON이 아닌 에러를 "요청 실패 (502)"로 표시하게 개선',
    lesson: '웹 → API → 저장소 순서로 한 계층씩 끊어서 진단' },
  { cat: '환경', title: 'Port 8081 was already in use',
    symptom: 'order-consumer 기동 실패 (APPLICATION FAILED TO START)',
    cause: '같은 앱을 중복 실행',
    fix: 'lsof -i :8081 / netstat -ano로 PID 확인 후 종료, 실행 창 하나만 유지',
    lesson: '포트는 한 번에 한 프로세스만 점유할 수 있어요' },
  { cat: '세션', title: 'kafka-ui 새로고침 시 로그인 풀림', featured: true,
    symptom: '같은 localhost의 kafka-ui(8989)를 열면 주문 앱(3000)이 401',
    cause: '쿠키는 포트를 구분하지 않음 + 두 앱 모두 쿠키 이름 SESSION → 서로 덮어씀',
    fix: 'server.servlet.session.cookie.name: ORDER_SESSION',
    lesson: '운영에서는 서비스별 도메인 분리, 관리 도구는 내부망으로' },
];

// ---------- 상태 ----------
let me = null;
let mode = 'login';
let pollTimer = null;
let pendingOrder = null;          // 로그인 후 이어서 할 주문
const qtyOf = {};                 // productId → 수량
const samples = [];               // API 응답 시간 기록

// ---------- 공통 API 호출 (응답 시간 기록) ----------
async function api(path, options = {}) {
  const started = performance.now();
  let status = 0;
  try {
    const res = await fetch(path, {
      credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json' },
      ...options,
    });
    status = res.status;
    const text = await res.text();
    const body = text ? safeJson(text) : null;
    if (!res.ok) {
      const err = new Error((body && body.message) || `요청 실패 (${res.status})`);
      err.status = res.status;
      throw err;
    }
    return body;
  } catch (err) {
    if (!err.status) err.message = err.message || '서버에 연결할 수 없어요';
    throw err;
  } finally {
    record(path, Math.round(performance.now() - started), status);
  }
}

function safeJson(text) {
  try { return JSON.parse(text); } catch { return null; }  // 502 HTML 등은 무시
}

function toast(message, isError = false) {
  const el = $('#toast');
  el.textContent = message;
  el.className = 'toast' + (isError ? ' error' : '');
  el.hidden = false;
  clearTimeout(toast.t);
  toast.t = setTimeout(() => (el.hidden = true), 2800);
}

// ---------- 로그인 ----------
const modal = $('#authModal');
function openLogin() {
  if (typeof modal.showModal === 'function') modal.showModal(); else modal.setAttribute('open', '');
  setTimeout(() => $('#fUser').focus(), 50);
}
function closeLogin() { modal.close ? modal.close() : modal.removeAttribute('open'); }

$('#loginOpen').addEventListener('click', openLogin);
$('#authClose').addEventListener('click', () => { pendingOrder = null; closeLogin(); });
document.querySelectorAll('[data-open-login]').forEach((b) => b.addEventListener('click', openLogin));
$('#demoBtn').addEventListener('click', () => (me ? document.getElementById('menu').scrollIntoView() : loginAs('demo', 'demo1234')));
$('#demoFill').addEventListener('click', () => { $('#fUser').value = 'demo'; $('#fPass').value = 'demo1234'; });

document.querySelectorAll('.tab').forEach((tab) => tab.addEventListener('click', () => {
  mode = tab.dataset.mode;
  document.querySelectorAll('.tab').forEach((t) => t.classList.toggle('on', t === tab));
  $('#authTitle').textContent = mode === 'login' ? '로그인' : '회원가입';
  $('#authSubmit').textContent = mode === 'login' ? '로그인' : '가입하고 시작하기';
}));

$('#authForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const username = $('#fUser').value.trim();
  const password = $('#fPass').value;
  try {
    if (mode === 'signup') {
      await api('/api/auth/signup', { method: 'POST', body: JSON.stringify({ username, password }) });
      toast('가입 완료! 바로 로그인할게요');
    }
    await loginAs(username, password);
  } catch (err) {
    toast(err.message, true);
  }
});

async function loginAs(username, password) {
  try {
    const user = await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ username, password }) });
    $('#authForm').reset();
    closeLogin();
    setUser(user);
    toast(`${user.username} 님, 환영해요`);
    if (pendingOrder) {
      const p = pendingOrder;
      pendingOrder = null;
      await order(p.productId, p.quantity, p.button);
    }
  } catch (err) {
    toast(err.message, true);
  }
}

$('#logoutBtn').addEventListener('click', async () => {
  await api('/api/auth/logout', { method: 'POST' }).catch(() => {});
  setUser(null);
  toast('로그아웃했어요');
});

function setUser(user) {
  me = user;
  $('#loginOpen').hidden = !!user;
  $('#userBox').hidden = !user;
  if (user) {
    $('#userName').textContent = user.username;
    $('#avatar').textContent = (user.username || '?').slice(0, 1);
    loadOrders();
  } else {
    stopPolling();
    $('#orderList').innerHTML = `<div class="empty-card"><p>로그인하면 주문 내역이 여기에 표시돼요.</p><button class="btn primary sm" id="emptyLogin">로그인</button></div>`;
    $('#emptyLogin').addEventListener('click', openLogin);
    $('#statOrders').textContent = '-';
    $('#statAvg').textContent = '-';
  }
}

// ---------- 메뉴 ----------
let products = [];
let filter = 'all';

async function loadMenu() {
  try {
    products = await api('/api/products');
    renderMenu();
  } catch (err) {
    $('#menuGrid').innerHTML = `<p class="empty">메뉴를 불러오지 못했어요 (${esc(err.message)})</p>`;
  }
}

function renderMenu() {
  const list = products.filter((p) => filter === 'all' || metaOf(p.name).cat === filter);
  $('#menuGrid').innerHTML = list.length === 0 ? '<p class="empty">해당하는 메뉴가 없어요</p>' : list.map((p) => {
    const m = metaOf(p.name);
    const q = qtyOf[p.id] || 1;
    const tag = m.tag ? `<span class="tag ${m.tag === 'NEW' ? 'new' : ''}">${m.tag}</span>` : '';
    return `
      <article class="item">
        <div class="ph" data-label="${esc(p.name)}">
          <img src="${photo(m.img)}" alt="${esc(p.name)}" loading="lazy" onerror="this.parentNode.classList.add('noimg');this.remove()">
          ${tag}
        </div>
        <div class="item-body">
          <h3>${esc(p.name)}</h3>
          <p>${esc(m.desc)}</p>
          <div class="item-foot">
            <span class="price">${won(p.price)}</span>
            <span class="qty" aria-label="수량">
              <button data-dec="${p.id}" aria-label="수량 빼기">−</button>
              <span id="q${p.id}">${q}</span>
              <button data-inc="${p.id}" aria-label="수량 더하기">+</button>
            </span>
          </div>
          <button class="btn primary order-btn" data-order="${p.id}">${won(p.price * q)} 주문하기</button>
        </div>
      </article>`;
  }).join('');
}

$('#menuFilters').addEventListener('click', (e) => {
  const cat = e.target.dataset.cat;
  if (!cat) return;
  filter = cat;
  document.querySelectorAll('#menuFilters .chip').forEach((c) => c.classList.toggle('on', c.dataset.cat === cat));
  renderMenu();
});

$('#menuGrid').addEventListener('click', async (e) => {
  const t = e.target.closest('button');
  if (!t) return;
  const inc = t.dataset.inc, dec = t.dataset.dec, id = t.dataset.order;
  if (inc || dec) {
    const pid = inc || dec;
    qtyOf[pid] = Math.min(10, Math.max(1, (qtyOf[pid] || 1) + (inc ? 1 : -1)));
    renderMenu();
    return;
  }
  if (id) {
    const productId = Number(id);
    const quantity = qtyOf[id] || 1;
    if (!me) {
      pendingOrder = { productId, quantity, button: null };
      toast('주문하려면 로그인이 필요해요');
      openLogin();
      return;
    }
    await order(productId, quantity, t);
  }
});

async function order(productId, quantity, button) {
  if (button) button.disabled = true;
  try {
    const o = await api('/api/orders', { method: 'POST', body: JSON.stringify({ productId, quantity }) });
    toast(`주문 #${o.id} 접수! 곧 준비돼요`);
    loadOrders();
  } catch (err) {
    handleError(err);
  } finally {
    if (button) button.disabled = false;
  }
}

// ---------- 내 주문 ----------
const STEP_NAMES = ['주문 접수', '주방 전달 (Kafka)', '준비 완료'];
const STATUS_TEXT = { PENDING: '처리 중', DONE: '완료', FAILED: '실패' };

function tookSec(o) {
  if (o.status !== 'DONE' || !o.updatedAt || !o.createdAt) return null;
  const s = (new Date(o.updatedAt) - new Date(o.createdAt)) / 1000;
  return s >= 0 && s < 3600 ? s : null;   // 시간대가 어긋난 값은 표시하지 않음
}

async function loadOrders() {
  if (!me) return;
  try {
    const orders = await api('/api/orders');
    renderOrders(orders);
    orders.some((o) => o.status === 'PENDING') ? startPolling() : stopPolling();
  } catch (err) {
    handleError(err);
  }
}

function renderOrders(orders) {
  $('#statOrders').textContent = orders.length;
  const took = orders.map(tookSec).filter((v) => v != null);
  $('#statAvg').textContent = took.length ? (took.reduce((a, b) => a + b, 0) / took.length).toFixed(1) + '초' : '-';

  if (orders.length === 0) {
    $('#orderList').innerHTML = `<div class="empty-card"><p>아직 주문이 없어요. 메뉴에서 첫 잔을 골라보세요.</p><a class="btn primary sm" href="#menu">메뉴 보기</a></div>`;
    return;
  }
  $('#orderList').innerHTML = orders.map((o) => {
    const m = metaOf(o.productName);
    const stepCls = (i) => {
      if (o.status === 'DONE') return 'done';
      if (o.status === 'FAILED') return i < 2 ? 'done' : 'fail';
      return i === 0 ? 'done' : i === 1 ? 'now' : '';
    };
    const s = tookSec(o);
    return `
      <article class="order">
        <div class="thumb"><img src="${photo(m.img, 200)}" alt="" loading="lazy" onerror="this.remove()"></div>
        <div>
          <h4>${esc(o.productName)} × ${o.quantity}</h4>
          <div class="meta">주문 #${o.id} · ${clock(o.createdAt)}${s != null ? ` · ${s.toFixed(1)}초 만에 처리` : ''}</div>
          <div class="progress">${STEP_NAMES.map((n, i) => `<div class="${stepCls(i)}">${o.status === 'FAILED' && i === 2 ? '처리 실패 (DLT)' : n}</div>`).join('')}</div>
        </div>
        <div class="right">
          <span class="status ${o.status}">${STATUS_TEXT[o.status] || esc(o.status)}</span>
          <span class="amt">${won(o.totalPrice)}</span>
        </div>
      </article>`;
  }).join('');
}

function startPolling() { if (!pollTimer) pollTimer = setInterval(loadOrders, 2000); }
function stopPolling() { clearInterval(pollTimer); pollTimer = null; }
$('#refreshBtn').addEventListener('click', () => (me ? loadOrders() : openLogin()));

// ---------- Ops Lab ----------
$('#chaosList').innerHTML = CHAOS.map((c, i) => `
  <div class="chaos">
    <div><h4>${c.title}</h4><p>${c.watch}</p></div>
    <button class="btn sm" data-chaos="${i}">실행</button>
  </div>`).join('');

$('#chaosList').addEventListener('click', async (e) => {
  const i = e.target.dataset.chaos;
  if (i == null) return;
  const c = CHAOS[i];
  const btn = e.target;
  btn.disabled = true;
  const started = performance.now();
  try {
    if (c.path === 'burst') {
      if (!me) { toast('주문 테스트는 로그인 후에 할 수 있어요', true); openLogin(); return; }
      const ids = products.map((p) => p.id);
      const results = await Promise.allSettled(Array.from({ length: 10 }, (_, k) =>
        api('/api/orders', { method: 'POST', body: JSON.stringify({ productId: ids[k % ids.length], quantity: 1 }) })));
      const ok = results.filter((r) => r.status === 'fulfilled').length;
      log(`주문 10건 → 성공 ${ok} / 실패 ${10 - ok} (${ms(started)})`, ok === 10);
      loadOrders();
    } else {
      await api(c.path);
      log(`${c.title} → 200 (${ms(started)})`, true);
    }
  } catch (err) {
    log(`${c.title} → ${err.status || 'ERR'} ${err.message} (${ms(started)})`, false);
  } finally {
    btn.disabled = false;
  }
});

const ms = (started) => `${Math.round(performance.now() - started)}ms`;

function log(text, ok) {
  const li = document.createElement('li');
  li.className = ok ? 'ok' : 'bad';
  li.textContent = `${new Date().toLocaleTimeString('ko-KR')}  ${text}`;
  $('#opsLog').prepend(li);
  while ($('#opsLog').children.length > 40) $('#opsLog').lastChild.remove();
}

function record(path, took, status) {
  samples.push({ path, took, bad: status === 0 || status >= 500 });
  if (samples.length > 40) samples.shift();
  $('#statLatency').textContent = took + 'ms';
  drawChart();
}

const chart = $('#latChart');
function drawChart() {
  const w = chart.clientWidth || 600, h = 190, pad = 28;
  if (samples.length === 0) {
    chart.innerHTML = `<text x="${w / 2}" y="${h / 2}" fill="#8f7b6c" font-size="13" text-anchor="middle">API를 호출하면 응답 시간이 여기에 그려져요</text>`;
    return;
  }
  const max = Math.max(500, ...samples.map((s) => s.took));
  const x = (i) => pad + (i * (w - pad - 8)) / Math.max(1, 39);
  const y = (v) => h - 20 - (v / max) * (h - 40);
  const grid = [0, 0.5, 1].map((r) => {
    const v = Math.round(max * r);
    return `<line x1="${pad}" x2="${w - 8}" y1="${y(v)}" y2="${y(v)}" stroke="#3a2a1f"/><text x="${pad - 6}" y="${y(v) + 4}" fill="#8f7b6c" font-size="10" text-anchor="end">${v >= 1000 ? (v / 1000).toFixed(1) + 's' : v}</text>`;
  }).join('');
  const line = samples.map((s, i) => `${x(i)},${y(s.took)}`).join(' ');
  const dots = samples.map((s, i) => `<circle cx="${x(i)}" cy="${y(s.took)}" r="${s.bad ? 4.5 : 3}" fill="${s.bad ? '#ff6b5b' : '#e3a464'}"><title>${esc(s.path)} ${s.took}ms</title></circle>`).join('');
  chart.setAttribute('viewBox', `0 0 ${w} ${h}`);
  chart.innerHTML = `${grid}<polyline points="${line}" fill="none" stroke="#e3a464" stroke-width="2"/>${dots}`;
}
const chartObserver = new ResizeObserver(drawChart);
chartObserver.observe(chart);

$('#copyCmd').addEventListener('click', async () => {
  try {
    await navigator.clipboard.writeText($('#cmdText').textContent);
    toast('명령어를 복사했어요');
  } catch {
    toast('복사에 실패했어요. 직접 선택해서 복사해 주세요', true);
  }
});

// ---------- Case Study ----------
const ARCH = [
  { n: 'Browser', d: '이 화면' },
  { n: 'Nginx', d: '정적 파일 · /api 프록시', hl: true },
  { n: 'order-api', d: 'Spring Boot · 8080', hl: true },
  { n: 'MySQL · Redis', d: '주문 장부 · 로그인 세션' },
  { n: 'Kafka', d: 'order-created 토픽', hl: true },
  { n: 'order-consumer', d: '주문 처리 · 8081' },
];
$('#arch').innerHTML = ARCH.map((a, i) =>
  `${i ? '<span class="arrow" aria-hidden="true">→</span>' : ''}<div class="node ${a.hl ? 'hl' : ''}"><b>${a.n}</b><span>${a.d}</span></div>`).join('');

const cats = ['전체', ...new Set(TROUBLES.map((t) => t.cat))];
let tFilter = '전체';
$('#troubleFilters').innerHTML = cats.map((c) => `<button class="chip ${c === tFilter ? 'on' : ''}" data-tcat="${c}">${c}</button>`).join('');
$('#troubleFilters').addEventListener('click', (e) => {
  const c = e.target.dataset.tcat;
  if (!c) return;
  tFilter = c;
  document.querySelectorAll('#troubleFilters .chip').forEach((b) => b.classList.toggle('on', b.dataset.tcat === c));
  renderTroubles();
});

function renderTroubles() {
  $('#troubleList').innerHTML = TROUBLES.map((t, i) => ({ ...t, no: i + 1 }))
    .filter((t) => tFilter === '전체' || t.cat === tFilter)
    .map((t) => `
      <details class="trouble">
        <summary><span class="num">#${String(t.no).padStart(2, '0')}</span><span class="ttl">${esc(t.title)}<span class="cat">${esc(t.cat)}</span></span></summary>
        <div class="body">
          <div><b>현상</b>${esc(t.symptom)}</div>
          <div><b>원인</b>${esc(t.cause)}</div>
          <div><b>해결</b>${esc(t.fix)}${t.featured ? ' · <a href="cardnews-session.html">카드뉴스 보기</a>' : ''}</div>
          <div><b>배운 점</b>${esc(t.lesson)}</div>
        </div>
      </details>`).join('');
}

function handleError(err) {
  if (err.status === 401) {
    toast('로그인이 만료됐어요. 다시 로그인해 주세요', true);
    setUser(null);
    return;
  }
  toast(err.message, true);
}

// ---------- 시작 ----------
renderTroubles();
drawChart();
loadMenu();
api('/api/auth/me').then(setUser).catch(() => setUser(null));
