// Rebrand 42TS -> FortiTalk across the source tree.
// Rewrites text sources only; build outputs, vendored thirdparty and toolchain
// directories are skipped. Run from the repository root.
const fs = require('node:fs');
const path = require('node:path');

const ROOT = process.cwd();
const SKIP_DIRS = new Set(['.git', '.gradle', '.gradle-user', '.toolchain', 'build', 'thirdparty', 'RTC', '.kotlin', '.idea']);
const EXT = new Set(['.kt', '.kts', '.xml', '.md', '.yml', '.yaml', '.properties', '.pro', '.js', '.json', '.txt']);
const SKIP_FILES = new Set(['populate_repo.js', 'rebrand.js']);

// Longest / most specific first.
const RULES = [
  ['FortyTwoTS', 'FortiTalk'],
  ['42 TS', 'FortiTalk'],
  ['42TS', 'FortiTalk'],
  ['42ts', 'fortitalk'],
  ['forty_two', 'brand_name'],
  ['TS42', 'FortiTalk'],
  ['ts42', 'fortitalk'],
  ['ts.fortytwo', 'ts.fortitalk'],
  ['ts/fortytwo', 'ts/fortitalk'],
  ['fortytwo', 'fortitalk'],
];

function walk(dir, out) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.isDirectory()) {
      if (SKIP_DIRS.has(entry.name)) continue;
      walk(path.join(dir, entry.name), out);
    } else {
      out.push(path.join(dir, entry.name));
    }
  }
  return out;
}

const files = walk(ROOT, []).filter((f) => EXT.has(path.extname(f).toLowerCase()) && !SKIP_FILES.has(path.basename(f)));
let changed = 0;
const totals = new Map();
for (const file of files) {
  let text = fs.readFileSync(file, 'utf8');
  let hits = 0;
  let next = text;
  for (const [from, to] of RULES) {
    const parts = next.split(from);
    if (parts.length > 1) {
      hits += parts.length - 1;
      totals.set(from, (totals.get(from) || 0) + parts.length - 1);
      next = parts.join(to);
    }
  }
  if (next !== text) {
    fs.writeFileSync(file, next, 'utf8');
    changed++;
    console.log(`rewrote ${path.relative(ROOT, file)} (${hits} replacements)`);
  }
}
console.log(`\n${changed} files changed`);
for (const [from, count] of totals) console.log(`  ${from} -> ${count}`);
