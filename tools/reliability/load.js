import http from 'k6/http';
import { check } from 'k6';
import exec from 'k6/execution';

const base = __ENV.LAB_URL;
if (!/^http:\/\/127\.0\.0\.1:\d+$/.test(base)) throw Error('local lab only');

export const options = {
  scenarios: {
    mixed: {
      executor: 'constant-arrival-rate',
      rate: Number(__ENV.LAB_RPS || 30), timeUnit: '1s', duration: __ENV.LAB_DURATION || '30s',
      preAllocatedVUs: Number(__ENV.LAB_RPS) >= 200 ? 40 : 12, maxVUs: 80,
    },
  },
  thresholds: {
    http_req_failed: ['rate==0'],
    checks: ['rate==1'],
    http_req_duration: ['p(95)<500'],
    dropped_iterations: ['count==0'],
  },
};

const optionsFor = name => ({
  headers: {Authorization: 'Bearer ' + __ENV.LAB_TOKEN, 'Content-Type': 'application/json'},
  tags: { name }, redirects: 0, timeout: '8s',
});

export default function () {
  const i = exec.scenario.iterationInTest;
  let r;
  if (i % 20 === 0) {
    const body = JSON.parse(__ENV.LAB_BODY);
    body.clientId = '10000000-0000-4000-8000-' + String(i).padStart(12, '0');
    r = http.post(base + '/api/v1/workouts', JSON.stringify(body), optionsFor('write'));
    check(r, { 'record saved': res => res.status === 201 && !!res.json('id') });
    return;
  }
  const path = i % 10 === 1 ? '/rankings/workout-volume?period=WEEKLY'
    : i % 10 === 2 ? '/workouts' : '/feeds';
  r = http.get(base + '/api/v1' + path, optionsFor(path));
  check(r, { 'list returned': res => res.status === 200 && Array.isArray(res.json('items')) });
}
