#!/usr/bin/env node
/**
 * 在仓库根目录安装 husky 钩子。
 *
 * 本仓库的 package.json 在 frontend/ 下，而 husky 需要以“仓库根目录”为基准
 * 计算 core.hooksPath；直接在 frontend/ 里执行 husky 会把 .husky/_ 装错位置。
 * 因此这里显式切换到仓库根目录再调用 husky。
 *
 * Docker 构建、CI 打包等没有 .git 的环境会自动跳过；也可以用 HUSKY=0 显式跳过。
 */
import { execFileSync } from 'node:child_process';
import { existsSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const packageDir = dirname(dirname(fileURLToPath(import.meta.url))); // frontend/
const repoRoot = dirname(packageDir);

if (process.env.HUSKY === '0' || !existsSync(join(repoRoot, '.git'))) {
  process.exit(0);
}

const huskyBin = join(packageDir, 'node_modules', 'husky', 'bin.js');
execFileSync(process.execPath, [huskyBin, '.husky'], { cwd: repoRoot, stdio: 'inherit' });
