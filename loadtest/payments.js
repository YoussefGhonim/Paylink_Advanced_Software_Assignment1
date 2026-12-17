// PayLink load test (brief 3.3): 100 payments per second for 1 minute against the mock billers.
// Run it from PowerShell (see docs/member4_Docs/load-test.md):
//   Get-Content loadtest\payments.js | docker run --rm -i --network paylink_default `
//     -e BASE_URL=http://app:8080 -e ADMIN_PHONE=... -e ADMIN_PASSWORD=... -e RATE=100 grafana/k6 run -
import http from 'k6/http';
import { check } from 'k6';
import encoding from 'k6/encoding';
import { Counter, Rate, Trend } from 'k6/metrics';

const BASE = __ENV.BASE_URL || 'http://localhost:8080';
const ADMIN = basicAuth(__ENV.ADMIN_PHONE, __ENV.ADMIN_PASSWORD);
const RATE = Number(__ENV.RATE || 100);            // payments started per second
const CUSTOMERS = Number(__ENV.CUSTOMERS || 100);  // more customers = fewer payments waiting for the same wallet
const PASSWORD = 'LoadTest12345';
const ELECTROCO_SERVICE = 1;           // seeded by Member 3 (V20)
const METER = '{"meter_number":"12345678901"}';   // a meter the ElectroCo mock knows

const completed = new Counter('payments_completed');
const paymentOk = new Rate('payment_completed_rate');
const payTime = new Trend('payment_request_ms', true);

export const options = {
    setupTimeout: '10m',
    scenarios: {
        payments: {
            executor: 'constant-arrival-rate',   // start 100 payments every second, whatever happens
            rate: RATE,
            timeUnit: '1s',
            duration: '1m',
            preAllocatedVUs: Math.max(RATE, 10),
            maxVUs: Math.max(RATE * 4, 40),
        },
    },
};

function basicAuth(phone, password) {
    return 'Basic ' + encoding.b64encode(`${phone}:${password}`);
}

// CSRF: GET /api/csrf gives the token (and sets the cookie); send it back in X-XSRF-TOKEN.
// /api/csrf is public, so it is called WITHOUT the password: every login costs a BCrypt check.
function send(method, path, body, auth, extraHeaders) {
    const authHeader = auth ? { Authorization: auth } : {};
    const token = http.get(`${BASE}/api/csrf`).json('token');
    const headers = Object.assign({ 'Content-Type': 'application/json', 'X-XSRF-TOKEN': token },
        authHeader, extraHeaders || {});
    return http.request(method, `${BASE}${path}`, body ? JSON.stringify(body) : null, { headers });
}

function digits(count) {
    let s = '';
    for (let i = 0; i < count; i++) {
        s += Math.floor(Math.random() * 10);
    }
    return s;
}

export function setup() {
    if (!__ENV.ADMIN_PHONE || !__ENV.ADMIN_PASSWORD) {
        throw new Error('Set ADMIN_PHONE and ADMIN_PASSWORD (an ADMIN user)');
    }
    // The brief's fraud rule allows 5 payments per customer per minute. For the load test only,
    // the admin raises it through Member 2's settings API (audited); teardown() sets it back.
    const raised = send('PUT', '/api/admin/settings/velocity.max_payments', { value: '100000' }, ADMIN);
    if (raised.status !== 200) {
        throw new Error(`Could not change velocity.max_payments: ${raised.status} ${raised.body}`);
    }

    const customers = [];
    for (let i = 0; i < CUSTOMERS; i++) {
        const phone = '015' + digits(8);
        const registered = send('POST', '/api/accounts/register', {
            fullName: `Load Test Customer ${i}`, phone, nationalId: '3' + digits(13), password: PASSWORD,
        });
        if (registered.status >= 300) {
            throw new Error(`Register failed: ${registered.status} ${registered.body}`);
        }
        const auth = basicAuth(phone, PASSWORD);
        const topUp = send('POST', '/api/wallet/top-up/card',
            { amount: '5000.00', fundingReference: `LOAD-${phone}` }, auth);
        if (topUp.status >= 300) {
            throw new Error(`Top-up failed (is PAYLINK_SIMULATION_CARD_APPROVED=true?): ${topUp.status} ${topUp.body}`);
        }
        customers.push(auth);
    }
    return { customers };
}

export default function (data) {
    const auth = data.customers[(__VU * 7 + __ITER) % data.customers.length];
    const key = `load-${__VU}-${__ITER}-${Date.now()}`;
    const res = send('POST', '/api/payments',
        { serviceId: ELECTROCO_SERVICE, billAmount: 10.00, inputData: METER }, auth, { 'Idempotency-Key': key });

    payTime.add(res.timings.duration);
    const ok = res.status < 300 && res.json('status') === 'COMPLETED';
    paymentOk.add(ok);
    if (ok) {
        completed.add(1);
    }
    check(res, { 'payment completed': () => ok });
}

export function teardown() {
    send('PUT', '/api/admin/settings/velocity.max_payments', { value: '5' }, ADMIN);
}
