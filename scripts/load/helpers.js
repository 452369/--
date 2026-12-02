import http from 'k6/http';
import { check } from 'k6';

export const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
export const PARTICIPANTS = Number(__ENV.PARTICIPANTS || 6);
export const THINK_TIME = Number(__ENV.THINK_TIME || 0.5);
export const MAX_VUS = Number(__ENV.MAX_VUS || 10000);
export const PAY_TYPE = __ENV.PAY_TYPE || 'MOCK';
export const QUICK = __ENV.QUICK === '1';

function parseUsers() {
  if (__ENV.USERS) {
    return __ENV.USERS.split(',')
      .map((item) => item.trim())
      .filter(Boolean)
      .map((item) => {
        const [username, password] = item.split(':');
        return { username, password: password || '123456' };
      });
  }

  return open('users.csv')
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line && !line.startsWith('#'))
    .slice(1)
    .map((line) => {
      const [username, password] = line.split(',');
      return { username: username.trim(), password: (password || '123456').trim() };
    });
}

const parsedUsers = parseUsers();
const limit = Number(__ENV.USER_LIMIT || 0);
export const USERS = limit > 0 ? parsedUsers.slice(0, limit) : parsedUsers;

function stage(vusVar, defaultVus, durationVar, defaultDuration) {
  return {
    target: Number(__ENV[vusVar] || defaultVus),
    duration: __ENV[durationVar] || defaultDuration,
  };
}

export function loadStages() {
  if (QUICK) {
    return [
      stage('V1', 20, 'D1', '10s'),
      stage('V2', 100, 'D2', '20s'),
      stage('V3', 500, 'D3', '30s'),
      stage('V4', 1000, 'D4', '30s'),
      { duration: '10s', target: 0 },
    ];
  }

  return [
    stage('V1', 100, 'D1', '1m'),
    stage('V2', 1000, 'D2', '2m'),
    stage('V3', 5000, 'D3', '3m'),
    stage('V4', MAX_VUS, 'D4', '2m'),
    { duration: '1m', target: 0 },
  ];
}

export function setupData() {
  if (!USERS.length) {
    throw new Error('没有可用压测账号：请配置 USERS 或 users.csv');
  }

  const tokens = [];

  for (const user of USERS) {
    const res = http.post(
      `${BASE_URL}/api/v1/auth/login`,
      JSON.stringify({ username: user.username, password: user.password }),
      { headers: { 'Content-Type': 'application/json' }, tags: { endpoint: 'setup-login' } }
    );

    const ok = check(res, {
      [`login ${user.username} http 200`]: (r) => r.status === 200,
      [`login ${user.username} biz ok`]: (r) => r.json('code') === 0,
    });

    if (ok) {
      const token = res.json('data.accessToken');
      if (token) tokens.push(token);
    }
  }

  if (!tokens.length) {
    throw new Error('所有压测账号登录失败，请检查账号密码或登录锁定状态');
  }

  let scriptId = Number(__ENV.SCRIPT_ID || 0);
  if (!scriptId) {
    const scriptRes = http.get(`${BASE_URL}/api/v1/scripts?page=1&size=1`, {
      headers: { Authorization: `Bearer ${tokens[0]}` },
      tags: { endpoint: 'setup-script' },
    });

    const ok = check(scriptRes, {
      'script list http 200': (r) => r.status === 200,
      'script list biz ok': (r) => r.json('code') === 0,
      'script exists': (r) => (r.json('data.records') || []).length > 0,
    });

    if (!ok) {
      throw new Error('获取压测剧本失败，请检查 SCRIPT_ID 或剧本列表接口');
    }

    scriptId = scriptRes.json('data.records[0].id');
  }

  return { tokens, scriptId };
}

export function pickToken(data) {
  return data.tokens[(__VU - 1) % data.tokens.length];
}

export function uniqueKey(prefix) {
  return `${prefix}-${__VU}-${__ITER}-${Date.now()}-${Math.random().toString(36).slice(2)}`;
}

export function phoneFor(vu) {
  return '138' + String(10000000 + (vu % 90000000)).padStart(8, '0');
}

export function buildOrderPayload(scriptId) {
  const players = Array.from({ length: PARTICIPANTS }, (_, i) => ({
    playerName: `压测玩家${i + 1}`,
    phone: phoneFor(__VU + i),
    seatNo: String(i + 1),
    leader: i === 0,
  }));

  return JSON.stringify({
    scriptId,
    orderType: 'FULL_CAR',
    playerCount: PARTICIPANTS,
    contactName: `压测联系人${__VU}`,
    contactPhone: phoneFor(__VU),
    players,
    remark: uniqueKey('loadtest-order'),
  });
}

export function createOrder(data) {
  return http.post(`${BASE_URL}/api/v1/orders`, buildOrderPayload(data.scriptId), {
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${pickToken(data)}`,
      'X-Idem-Key': uniqueKey('loadtest-create'),
    },
    tags: { endpoint: 'create-order' },
  });
}

export function payOrder(data, orderId) {
  return http.post(`${BASE_URL}/api/v1/orders/${orderId}/pay`, JSON.stringify({ payType: PAY_TYPE }), {
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${pickToken(data)}`,
      'X-Idem-Key': uniqueKey('loadtest-pay'),
    },
    tags: { endpoint: 'pay-order' },
  });
}

export function bizOk(res) {
  return res.status === 200 && res.json('code') === 0;
}
