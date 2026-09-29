const esbuild = require('esbuild');

esbuild.build({
  entryPoints: ['js/src/index.ts', 'js/src/core/ai/workers/ai.worker.ts'],
  bundle: true,
  outdir: 'js/dist',
  minify: true,
  sourcemap: true,
  format: 'esm',
  splitting: true,
  target: ['es2020']
}).catch(() => process.exit(1));
