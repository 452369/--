import { sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';
import {
  loadStages,
  setupData,
  createOrder,
  payOrder,
  bizOk,
  THINK_TIME,
} from './helpers.js';

const createFail = new Rate('create_fail');
const payFail = new Rate('pay_fail');
const createDuration = new Trend('create_order_duration');
const payDuration = new Trend('pay_order_duration');

export const options = {
  scenarios: {
    order_flow: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: loadStages(),
      gracefulStop: '30s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1800'],
    create_order_duration: ['p(95)<1500'],
    pay_order_duration: ['p(95)<1800'],
    create_fail: ['rate<0.01'],
    pay_fail: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
};

export function setup() {
  return setupData();
}

export default function (data) {
  const createRes = createOrder(data);
  const createOk = bizOk(createRes);
  createFail.add(!createOk);
  createDuration.add(createRes.timings.duration);

  if (!createOk) {
    sleep(THINK_TIME);
    return;
  }

  const orderId = createRes.json('data.id');
  if (!orderId) {
    payFail.add(true);
    sleep(THINK_TIME);
    return;
  }

  const payRes = payOrder(data, orderId);
  const payOk = bizOk(payRes);
  payFail.add(!payOk);
  payDuration.add(payRes.timings.duration);

  sleep(THINK_TIME);
}
