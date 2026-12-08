// CampusOverflow 端到端冒烟脚本（零依赖，Node 18+）
// 用法：
//   node scripts/e2e-smoke.mjs --base http://127.0.0.1:5173
//   node scripts/e2e-smoke.mjs --base http://127.0.0.1:5174 --skip-write
// 参数：
//   --base        被测入口，默认取环境变量 E2E_BASE，否则 http://127.0.0.1:5173
//   --skip-write  只做读操作，不注册、不发问（用于已有数据的线上环境）
// 退出码：全部 PASS 为 0，有 FAIL 为 1。

const args = process.argv.slice(2);
const getArg = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};

const base = (getArg('--base', process.env.E2E_BASE || 'http://127.0.0.1:5173')).replace(/\/$/, '');
const skipWrite = args.includes('--skip-write');
const suffix = String(Date.now()).slice(-6);
const username = `e2e${suffix}`;
const password = `Passw0rd!${suffix}`;
const title = `E2E 冒烟验证问题 ${suffix}`;

const cookies = new Map();
let csrfToken = null;
const results = [];

function storeCookies(res) {
  const raw = typeof res.headers.getSetCookie === 'function'
    ? res.headers.getSetCookie()
    : [res.headers.get('set-cookie')].filter(Boolean);
  for (const line of raw) {
    const [pair] = line.split(';');
    const idx = pair.indexOf('=');
    if (idx > 0) cookies.set(pair.slice(0, idx).trim(), pair.slice(idx + 1).trim());
  }
  if (cookies.has('XSRF-TOKEN')) csrfToken = decodeURIComponent(cookies.get('XSRF-TOKEN'));
}

async function call(method, path, body, opts = {}) {
  const headers = { Accept: opts.accept || 'application/json' };
  if (cookies.size) {
    headers.Cookie = [...cookies].map(([k, v]) => `${k}=${v}`).join('; ');
  }
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (csrfToken && method !== 'GET' && method !== 'HEAD') headers['X-XSRF-TOKEN'] = csrfToken;
  const res = await fetch(base + path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
    redirect: 'manual',
  });
  storeCookies(res);
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* 非 JSON 响应保留原文 */ }
  return { status: res.status, text, json };
}

function record(name, ok, detail) {
  results.push({ name, ok, detail });
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  — ' + detail : ''}`);
}

async function step(name, fn) {
  try {
    const detail = await fn();
    record(name, true, detail);
  } catch (err) {
    record(name, false, err.message);
  }
}

function expect(cond, message) {
  if (!cond) throw new Error(message);
}

await step('主页可访问（SPA 首屏）', async () => {
  const r = await call('GET', '/', undefined, { accept: 'text/html' });
  expect(r.status === 200, `期望 200，实际 ${r.status}`);
  expect(/<div id="root"|<div id='root'/.test(r.text), '未找到 React 挂载点');
  return 'HTTP 200';
});

await step('CSRF 握手', async () => {
  const r = await call('GET', '/api/v1/auth/csrf');
  expect(r.status === 200, `期望 200，实际 ${r.status}`);
  expect(!!csrfToken, '响应未下发 XSRF-TOKEN Cookie');
  return 'XSRF-TOKEN 已下发';
});

if (!skipWrite) {
  await step('注册新用户', async () => {
    const r = await call('POST', '/api/v1/auth/register', {
      username, displayName: `E2E${suffix}`, email: `${username}@example.com`,
      password, college: '计算机学院', className: '软件工程',
    });
    expect(r.status === 201, `期望 201，实际 ${r.status} ${r.text.slice(0, 160)}`);
    return username;
  });
}

await step('登录', async () => {
  if (skipWrite) throw new Error('已跳过（--skip-write）');
  const r = await call('POST', '/api/v1/auth/login', { username, password });
  expect(r.status === 200, `期望 200，实际 ${r.status} ${r.text.slice(0, 160)}`);
  return 'HTTP 200';
});

await step('当前用户 /me', async () => {
  if (skipWrite) throw new Error('已跳过（--skip-write）');
  const r = await call('GET', '/api/v1/auth/me');
  expect(r.status === 200, `期望 200，实际 ${r.status}`);
  expect(r.json && r.json.username === username, `返回用户不是 ${username}`);
  return r.json.username;
});

let courseId = null;
await step('课程列表', async () => {
  const r = await call('GET', '/api/v1/courses');
  expect(r.status === 200, `期望 200，实际 ${r.status}`);
  const items = Array.isArray(r.json) ? r.json : (r.json?.items ?? []);
  if (items.length) courseId = items[0].id ?? null;
  return `${items.length} 门课程${courseId ? '，首门 id=' + courseId : '（空库，发问不带课程）'}`;
});

let questionId = null;
if (!skipWrite) {
  await step('发布问题', async () => {
    const r = await call('POST', '/api/v1/questions', {
      courseId,
      title,
      body: '这是端到端冒烟脚本创建的验证问题，用于确认发布链路与读模型一致。',
      tags: ['e2e', '冒烟'],
    });
    expect(r.status === 201, `期望 201，实际 ${r.status} ${r.text.slice(0, 200)}`);
    questionId = r.json?.id ?? null;
    expect(!!questionId, '响应缺少问题 id');
    return `id=${questionId}`;
  });

  await step('问题详情', async () => {
    if (!questionId) throw new Error('发布问题未成功，跳过');
    const r = await call('GET', `/api/v1/questions/${questionId}`);
    expect(r.status === 200, `期望 200，实际 ${r.status}`);
    expect(r.json?.title === title, '详情标题与提交内容不一致');
    return title;
  });

  await step('问题列表包含新问题', async () => {
    if (!questionId) throw new Error('发布问题未成功，跳过');
    const r = await call('GET', '/api/v1/questions?page=1&size=20');
    expect(r.status === 200, `期望 200，实际 ${r.status}`);
    const items = r.json?.items ?? [];
    expect(items.some((q) => q.id === questionId), '列表首屏未出现刚发布的问题');
    return `第 1 页 ${items.length} 条命中`;
  });

  await step('搜索命中', async () => {
    if (!questionId) throw new Error('发布问题未成功，跳过');
    // 读模型按 co.qa.view-flush-interval-ms（默认 60s）批量刷新，刚发布的问题可能暂时搜不到。
    // 这里按 10s 间隔重试，最多等 80s，避免把「索引延迟」误判成「搜索坏了」。
    for (let attempt = 1; attempt <= 8; attempt += 1) {
      const r = await call('GET', '/api/v1/search/questions?q=' + encodeURIComponent('冒烟') + '&page=1&size=20');
      expect(r.status === 200, `期望 200，实际 ${r.status}`);
      const items = r.json?.items ?? [];
      if (items.some((q) => q.id === questionId)) {
        return `第 ${attempt} 次命中，共 ${r.json?.total ?? items.length} 条`;
      }
      if (attempt < 8) await new Promise((done) => setTimeout(done, 10000));
    }
    throw new Error('80s 内未检索到刚发布的问题（读模型刷新延迟过长）');
  });
}

await step('登出', async () => {
  if (skipWrite) throw new Error('已跳过（--skip-write）');
  const r = await call('POST', '/api/v1/auth/logout');
  expect(r.status === 204, `期望 204，实际 ${r.status}`);
  return 'HTTP 204';
});

await step('登出后 /me 返回 401', async () => {
  if (skipWrite) throw new Error('已跳过（--skip-write）');
  const r = await call('GET', '/api/v1/auth/me');
  expect(r.status === 401, `期望 401，实际 ${r.status}`);
  return 'HTTP 401';
});

const passed = results.filter((r) => r.ok).length;
const failed = results.length - passed;
console.log(`\n入口 ${base}`);
console.log(`合计 ${results.length} 项：PASS ${passed}，FAIL ${failed}`);
process.exit(failed === 0 ? 0 : 1);
