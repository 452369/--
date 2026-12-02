import { sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';
import {
  loadStages,
  setupData,
  createOrder,
  bizOk,
  THINK_TIME,
} from './helpers.js';

const bizFail = new Rate('biz_fail');
const createDuration = new Trend('create_order_duration');

export const options = {
  scenarios: {
    order_clicks: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: loadStages(),
      gracefulStop: '30s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1500'],
    create_order_duration: ['p(95)<1500'],
    biz_fail: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
};

export function setup() {
  return setupData();
}

export default function (data) {
  const res = createOrder(data);
  const ok = bizOk(res);

  bizFail.add(!ok);
  createDuration.add(res.timings.duration);

  sleep(THINK_TIME);
}
