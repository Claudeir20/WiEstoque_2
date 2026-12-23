const test = require('node:test'); const assert = require('node:assert/strict'); const fs = require('node:fs'); const path = require('node:path'); const Module = require('node:module'); const ts = require('typescript');
const filename = path.join(__dirname, '../src/movementDate.ts'); const loaded = new Module(filename, module); loaded._compile(ts.transpileModule(fs.readFileSync(filename, 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS } }).outputText, filename); const { movementDateRange, movementDateError, formatDateInput } = loaded.exports
const now = new Date(2026, 11, 23, 22, 30)

test('Allows today and up to 30 days back in local time', () => {
  assert.deepEqual(movementDateRange(now), { min: '2026-11-23', max: '2026-12-23' })
  assert.equal(movementDateError('2026-12-23', now), '')
  assert.equal(movementDateError('2026-11-23', now), '')
})

test('Rejects empty, future and too old dates', () => {
  assert.match(movementDateError('', now), /Informe/)
  assert.match(movementDateError('2026-12-24', now), /futura/)
  assert.match(movementDateError('2026-11-22', now), /30 dias/)
  assert.equal(formatDateInput('2026-12-20'), '20/12/2026')
})
