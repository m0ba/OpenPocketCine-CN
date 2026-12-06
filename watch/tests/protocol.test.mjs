import assert from "node:assert/strict"
import { readFileSync } from "node:fs"

const source = readFileSync(new URL("../src/pages/index/index.ux", import.meta.url), "utf8")

assert.match(source, /const FRAME_INTERVAL_MS = 2000/)
assert.match(source, /sendCommand\(3\)/)
assert.match(source, /sendCommand\(1\)/)
assert.match(source, /action: action/)
assert.ok(source.includes('+ "/status?t="'))
assert.ok(source.includes('+ "/frame_small.jpg?t="'))

console.log("watch protocol source checks passed")
