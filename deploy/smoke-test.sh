#!/usr/bin/env sh
# 部署后冒烟测试：健康检查 + CSRF 接口 + 前端 SPA
set -eu

BASE_URL="${BASE_URL:-http://localhost}"

echo "Smoke test against $BASE_URL"

curl -fsS "$BASE_URL/actuator/health" | grep -q '"status":"UP"'
echo "  [OK] /actuator/health = UP"

curl -fsS "$BASE_URL/api/v1/auth/csrf" | grep -q 'X-XSRF-TOKEN'
echo "  [OK] /api/v1/auth/csrf = 200"

curl -fsS "$BASE_URL/" | grep -q 'CampusOverflow'
echo "  [OK] / (SPA) = 200"

echo "Smoke test passed."