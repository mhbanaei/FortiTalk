// Decompress zstd session logs and search for adb/wifi connection hints.
const fs = require('node:fs');
const zlib = require('node:zlib');
const path = require('node:path');

const dir = process.argv[2];
const needle = new RegExp(process.argv[3] || 'adb', 'i');

function walk(d) {
  const out = [];
  for (const e of fs.readdirSync(d, { withFileTypes: true })) {
    const p = path.join(d, e.name);
    if (e.isDirectory()) out.push(...walk(p));
    else out.push(p);
  }
  return out;
}

for (const file of walk(dir)) {
  if (!file.endsWith('.zstd')) continue;
  const raw = fs.readFileSync(file);
  let text;
  try {
    text = zlib.zstdDecompressSync(raw).toString('utf8');
  } catch (e) {
    console.log('DECOMPRESS FAIL', file, e.message);
    continue;
  }
  console.log('=== file', path.basename(file), 'bytes', text.length);
  const lines = text.split('\n');
  for (const line of lines) {
    if (needle.test(line)) {
      console.log(line.slice(0, 800));
    }
  }
}
