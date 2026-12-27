#!/usr/bin/env bash
# 一键启动：MySQL -> 后端 -> 后台前端
set -e
cd "$(dirname "$0")/.."
ROOT=$(pwd)

echo "==> 1/3 启动 MySQL 容器（端口 3307）"
if docker ps --format '{{.Names}}' | grep -q '^parking-mysql$'; then
  echo "    parking-mysql 已在运行，跳过创建"
elif docker ps -a --format '{{.Names}}' | grep -q '^parking-mysql$'; then
  echo "    发现已存在的 parking-mysql，直接启动"
  docker start parking-mysql >/dev/null
else
  docker compose -f deploy/docker-compose.yml up -d
fi
echo "    等待 MySQL 就绪..."
for i in $(seq 1 30); do
  if docker exec parking-mysql mysqladmin ping -h127.0.0.1 -uroot -proot123456 --silent >/dev/null 2>&1; then
    echo "    MySQL 已就绪"
    break
  fi
  sleep 2
done

echo "==> 2/3 构建并启动后端（8080）"
cd "$ROOT/parking-backend"
mvn -q -DskipTests package
PID=$(lsof -nP -iTCP:8080 -sTCP:LISTEN -t 2>/dev/null || true)
[ -n "$PID" ] && kill -9 "$PID" && sleep 2 || true
cd parking-server/target
nohup java -jar smart-parking-server.jar > /tmp/parking.log 2>&1 &
echo "    日志：/tmp/parking.log"
for i in $(seq 1 30); do
  if curl -s -o /dev/null http://127.0.0.1:8080/api/auth/login; then
    echo "    后端已启动"
    break
  fi
  sleep 2
done

echo "==> 3/3 启动后台前端（5173）"
cd "$ROOT/parking-admin-web"
[ -d node_modules ] || npm install --registry=https://registry.npmmirror.com
WEB_PID=$(lsof -nP -iTCP:5173 -sTCP:LISTEN -t 2>/dev/null || true)
[ -n "$WEB_PID" ] && kill -9 "$WEB_PID" && sleep 1 || true
nohup npm run dev > /tmp/parking-web.log 2>&1 &
sleep 5

echo ""
echo "✅ 全部启动完成"
echo "   运营后台：http://localhost:5173   （admin / 123456）"
echo "   接口文档：http://localhost:8080/swagger-ui.html"
echo "   后端日志：/tmp/parking.log"
