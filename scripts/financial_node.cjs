const { createRequire } = require('node:module');
const { readFileSync } = require('node:fs');
const path = require('node:path');

const frontend = path.resolve(__dirname, '../../frontend');
const esbuild = createRequire(path.join(frontend, 'package.json'))('esbuild');
const { outputFiles } = esbuild.buildSync({
  stdin: {
    contents: "export { simulateOfflineFinancialPlan } from './src/app/core/offline/offline-financial.util';",
    resolveDir: frontend,
  },
  bundle: true,
  platform: 'node',
  format: 'cjs',
  write: false,
});
const runtime = { exports: {} };
new Function('module', 'exports', outputFiles[0].text)(runtime, runtime.exports);
const cases = JSON.parse(readFileSync(0, 'utf8'));
const results = cases.map((input) => {
  const [rateType, ratePeriod, capDays, rate] = input.comp;
  return runtime.exports.simulateOfflineFinancialPlan({
    amount: Number(input.amount),
    installments: input.n,
    currency: input.currency,
    purchaseDateTime: input.purchase,
    cutoffDay: input.cutoffDay,
    cutoffTime: input.cutoffTime,
    paymentDay: input.paymentDay,
    rateType,
    ratePeriod,
    capDays,
    rateDecimal: Number(rate),
    applyGracePeriod: input.grace,
  });
});
process.stdout.write(JSON.stringify(results));
