// Scan the local /24 for hosts exposing adb-over-WiFi (TCP 5555) and
// for the Android wireless-debugging pairing service.
const net = require('node:net');

const BASE = process.env.SCAN_BASE || '192.168.1';
const PORTS = (process.env.SCAN_PORTS || '5555').split(',').map(Number);
const TIMEOUT = Number(process.env.SCAN_TIMEOUT || 600);

function probe(host, port) {
  return new Promise((resolve) => {
    const sock = new net.Socket();
    let done = false;
    const finish = (open) => {
      if (done) return;
      done = true;
      sock.destroy();
      resolve(open);
    };
    sock.setTimeout(TIMEOUT);
    sock.once('connect', () => finish(true));
    sock.once('timeout', () => finish(false));
    sock.once('error', () => finish(false));
    sock.connect(port, host);
  });
}

(async () => {
  const hosts = [];
  for (let i = 1; i <= 254; i++) hosts.push(`${BASE}.${i}`);
  const results = [];
  const CONCURRENCY = 64;
  let idx = 0;
  async function worker() {
    while (idx < hosts.length) {
      const host = hosts[idx++];
      const open = [];
      for (const port of PORTS) {
        if (await probe(host, port)) open.push(port);
      }
      if (open.length) {
        results.push({ host, ports: open });
        console.log(`OPEN ${host} -> ${open.join(',')}`);
      }
    }
  }
  await Promise.all(Array.from({ length: CONCURRENCY }, worker));
  console.log('DONE', JSON.stringify(results));
})();
