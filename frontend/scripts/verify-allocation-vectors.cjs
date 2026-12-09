// Executes the actual TypeScript engine against the same fixtures as Java.
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const ts = require("typescript");
const root = path.resolve(__dirname, "..");
function load(relative) {
  const source = fs.readFileSync(path.join(root, relative), "utf8");
  const output = ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2020 },
  }).outputText;
  const compiled = { exports: {} };
  new Function("require", "module", "exports", output)((name) => {
    assert.equal(name, "@/lib/prng", "Unexpected engine runtime dependency");
    return load("lib/prng.ts");
  }, compiled, compiled.exports);
  return compiled.exports;
}
const { allocate } = load("lib/allocation/engine.ts");
const { mulberry32, seededHash } = load("lib/prng.ts");
// The fixtures shared with the Java tests live in backend/version2; when the legacy backend/version1
// copy is present as well, both must still agree.
const vector = JSON.parse(fs.readFileSync(path.join(root, "../backend/version2/web/src/test/resources/allocation-vectors.json"), "utf8"));
const legacy = path.join(root, "../backend/version1/src/test/resources/allocation-vectors.json");
if (fs.existsSync(legacy)) assert.deepEqual(JSON.parse(fs.readFileSync(legacy, "utf8")), vector, "Backend allocation fixtures must agree");
const now = new Date(vector.now);
for (const [policy, expected] of Object.entries(vector.expected)) {
  const result = allocate(vector.candidates, policy, {}, vector.seed, now);
  assert.equal(result.winner.waitlistEntryId, expected.winner, policy);
  assert.deepEqual(result.candidates.map((c) => c.computedScore), expected.scores, policy);
}
for (const [id, draw] of Object.entries(vector.randomDraws)) {
  assert.equal(mulberry32(seededHash(vector.seed, id))(), draw, id);
}
const capped = vector.candidates.map((c) => ({ ...c, recentAccessCount: 1 }));
assert.equal(allocate(capped, "ROUND_ROBIN", {}, vector.seed, now).winner, null);
assert.equal(allocate([], "FCFS", {}, vector.seed, now).winner, null);
const hybrid = allocate(vector.candidates, "HYBRID", {}, vector.seed, now);
const reversed = allocate([...vector.candidates].reverse(), "HYBRID", {}, vector.seed, now);
assert.deepEqual(reversed.winner, hybrid.winner);
assert.deepEqual([...reversed.candidates].reverse(), hybrid.candidates);
const tiny = allocate(vector.candidates, "NEED", { needWeight: 1e-12, waitTimeWeight: 0 }, vector.seed, now);
assert.equal(tiny.winner.waitlistEntryId, vector.expected.NEED.winner);
assert.equal(tiny.candidates[1].computedScore, 0.0009);
console.log("Allocation vectors passed: four policies, UUID ties, PRNG, capped/empty queues, permutation and tiny weights.");
