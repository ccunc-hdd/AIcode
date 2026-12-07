> 【占位符说明】本文档中的服务器地址、密钥与密码均为模拟占位值，非真实可用凭据，部署时请自行配置。
# 119 服务器发布 SOP（慧点点 base-ry）

> **目标机**：`YOUR_SERVER_IP`  
> **适用范围**：`base-ry` 前端 / 后端 / 低代码构建服务的常规发版  
> **依据**：仓库部署产物 + 历史实发记录（2026-11 前后）  
> **注意**：本机若无法直连 22 端口，需经跳板 / VPN / 1Panel 终端执行远端步骤

---

## 0. 发布前速查

| 项 | 值 |
|---|---|
| 外网入口 | `http://YOUR_SERVER_IP/`（Nginx `:80`） |
| 后端 API | `http://127.0.0.1:8080`（经 Nginx `/prod-api/` 反代） |
| 项目根目录（宿主机） | `/data/hdd` |
| 前端静态 | `/data/hdd/huidiandian-ui/dist` |
| 后端 JAR | `/data/hdd/huidiandian-admin/target/huidiandian-admin.jar` |
| 低代码构建服务 | `:3000`（产物目录常挂到 UI `modules`） |
| AI 工作台 DSH | `:3081` |
| Octop | `:8088`，目录 `/opt/octop` |
| 生产前端 API 前缀 | `/prod-api`（见 `huidiandian-ui/.env.production`） |
| DSH SSO（生产） | `http://YOUR_SERVER_IP/common/dsh` |

### 相关端口一览

| 端口 | 服务 |
|---:|---|
| 80 | Nginx（前端静态 + `/prod-api` 反代） |
| 8080 | Spring Boot（`huidiandian-admin.jar`） |
| 3000 | `lowcode-build-service` |
| 3081 | DSH |
| 8088 | Octop |
| 3306 / Redis | MySQL / Redis（按机内实际） |

### 发版类型选择

| 变更范围 | 需要发什么 |
|---|---|
| 仅前端 Vue | 前端 `dist` |
| 仅后端 Java | `huidiandian-admin.jar` + 重启 |
| 流程设计器 UI | `warm-flow-ui` 静态资源（方案 A 走 Nginx 托管） |
| 低代码编译能力 | `lowcode-build-service` 镜像/进程 |
| Octop / SSO | 见附录 A（独立目录，不走 `/data/hdd`） |

---

## 1. 发布门禁（必须全部勾选）

- [ ] 代码已合并到目标分支，本地可编译通过
- [ ] 本次变更清单明确（前端 / 后端 / 构建服务 / SQL 补丁）
- [ ] **禁止**在服务器上临场手写 SQL；库结构变更走已评审的 `sql/patch/*.sql`，并由人工确认后执行
- [ ] 确认 119 上 **8080 未被其他项目占用**（例如 JeecgBoot）
- [ ] 已准备回滚包：旧 `dist` 目录备份 + 旧 `huidiandian-admin.jar` 备份
- [ ] 通知窗口：允许短暂中断后端（重启约 2～3 分钟）

---

## 2. 本地构建

> 使用 **JDK 17+**（勿用本机默认 JDK 8）。

### 2.1 后端

```bash
# 项目根目录
export JAVA_HOME=.../jdk-17   # Windows 示例：C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot
mvn clean package -DskipTests -pl huidiandian-admin -am
```

产物：

```text
huidiandian-admin/target/huidiandian-admin.jar
```

### 2.2 前端

```bash
cd huidiandian-ui
npm ci          # 或 npm install（已有 lock 时优先 ci）
npm run build:prod
```

产物：

```text
huidiandian-ui/dist/
```

核对：`huidiandian-ui/.env.production` 中

- `VITE_APP_BASE_API='/prod-api'`
- `VITE_DSH_SSO_BASE_URL` 指向 `http://YOUR_SERVER_IP/common/dsh`

### 2.3（可选）Warm-Flow 设计器静态资源

若改了 `warm-flow-ui`，按仓库脚本或方案 A：

1. 在 `warm-flow-ui` 执行生产构建
2. 将产物同步到服务器 Nginx 托管目录（常见为站点下 `warm-flow-ui/`）
3. 确保站点配置含：
   - `location = /prod-api/warm-flow-ui/config` → 反代 Java
   - `location /prod-api/warm-flow-ui/` → 静态 `alias`

参考：`huidiandian-ui/deploy/1panel-huidiandian-ui.conf`

### 2.4（可选）低代码构建服务

```bash
cd lowcode-build-service
# 按服务器部署方式：docker compose build / 或本机打包后上传
```

生产挂载约定（compose 示例）：

```text
/opt/1panel/www/sites/huidiandian-ui/index/modules  →  /app/output
```

若 119 实际以 `/data/hdd/huidiandian-ui/dist/modules` 为产出目录，**以机上现网挂载为准**，不要照抄未核验路径。

---

## 3. 上传产物到 119

> 以下路径以现网记录 `/data/hdd` 为准。上传方式任选：`scp` / `rsync` / 1Panel 文件管理。

### 3.1 备份（服务器上先做）

```bash
TS=$(date +%Y%m%d-%H%M%S)
mkdir -p /data/hdd/backup/$TS

# 后端
cp -a /data/hdd/huidiandian-admin/target/huidiandian-admin.jar \
      /data/hdd/backup/$TS/huidiandian-admin.jar

# 前端
cp -a /data/hdd/huidiandian-ui/dist \
      /data/hdd/backup/$TS/dist
```

### 3.2 上传后端

```bash
# 本机执行（示例）
scp huidiandian-admin/target/huidiandian-admin.jar \
    root@YOUR_SERVER_IP:/data/hdd/huidiandian-admin/target/huidiandian-admin.jar
```

### 3.3 上传前端

推荐先传到临时目录再原子替换，避免半包：

```bash
# 本机
rsync -avz --delete huidiandian-ui/dist/ \
  root@YOUR_SERVER_IP:/data/hdd/huidiandian-ui/dist.new/

# 服务器
mv /data/hdd/huidiandian-ui/dist /data/hdd/huidiandian-ui/dist.old.$TS
mv /data/hdd/huidiandian-ui/dist.new /data/hdd/huidiandian-ui/dist
```

> **不要误删** `modules/` 下已发布的低代码动态页产物（若 `modules` 位于 `dist` 内，同步时务必排除或单独保留）。

建议 rsync 排除示例：

```bash
rsync -avz --delete \
  --exclude 'modules/' \
  huidiandian-ui/dist/ root@YOUR_SERVER_IP:/data/hdd/huidiandian-ui/dist/
```

---

## 4. 重启与生效

### 4.1 后端（systemd）

```bash
# 服务名以机上实际为准，常见为 huidiandian / hdd / huidiandian-admin
systemctl list-units --type=service | grep -iE 'hdd|huidiandian'

systemctl restart <服务名>
systemctl status <服务名> --no-pager
```

若暂无 systemd、使用仓库脚本：

```bash
cd /data/hdd/huidiandian-admin/target   # 或 jar 实际所在目录
# 将 hdd.sh 与 jar 放同目录后：
./hdd.sh restart
./hdd.sh status
```

### 4.2 前端

静态覆盖后一般**无需重启 Nginx**。若改了站点 conf：

```bash
nginx -t && nginx -s reload
# 或 1Panel → OpenResty → 重载
```

### 4.3 低代码构建服务

```bash
# Docker 示例
cd /path/to/lowcode-build-service
docker compose up -d --build
docker compose ps
curl -sS http://127.0.0.1:3000/   # 按实际健康检查路径调整
```

---

## 5. 发布后验收

按顺序执行：

1. **进程 / 端口**
   ```bash
   ss -lntp | grep -E ':80|:8080|:3000'
   curl -sI http://127.0.0.1:8080/ | head
   curl -sI http://127.0.0.1/ | head
   ```
2. **登录页**：浏览器打开 `http://YOUR_SERVER_IP/`，强制刷新（Ctrl+F5）
3. **接口**：登录后看网络面板，`/prod-api/getInfo` 等返回 200
4. **上传资源**：访问任意 `/profile/...` 图片，确认不是 `index.html`
5. **流程设计器**（若本次相关）：打开流程设计页，静态资源与 `/prod-api/warm-flow-ui/config` 正常
6. **低代码发布**（若本次相关）：对测试页执行「编译测试版」，确认构建服务 `:3000` 无报错，`modules` 有新产物
7. **AI / Octop**（若本次相关）：`http://YOUR_SERVER_IP:8088` 健康检查；SSO 跳转可用

---

## 6. 回滚

```bash
# 后端
cp -a /data/hdd/backup/$TS/huidiandian-admin.jar \
      /data/hdd/huidiandian-admin/target/huidiandian-admin.jar
systemctl restart <服务名>

# 前端
rm -rf /data/hdd/huidiandian-ui/dist
cp -a /data/hdd/backup/$TS/dist /data/hdd/huidiandian-ui/dist
```

回滚后重复第 5 节验收。

---

## 7. 常见故障

| 现象 | 排查 |
|---|---|
| 后端起不来，日志 `Port 8080 was already in use` | `ss -lntp \| grep 8080`，停掉占用进程（常见误启 Jeecg 等） |
| 前端能开、接口全挂 | Nginx `/prod-api/` 是否反代到本机 8080；后端是否已 `Started` |
| 刷新深链 404 | 站点须 `try_files ... /index.html`，`error_page 404 /index.html` |
| `/profile/` 变成 HTML | 缺少 `/profile/` 反代到 Java（见 `1panel-huidiandian-ui.conf`） |
| 页面发布失败 / 编译超时 | 查 `:3000` 构建服务；核对 `OUTPUT_DIR` 挂载与权限 |
| 上传失败 / 附件丢失 | 核对服务器 `huidiandian.profile` 指向的上传目录是否存在且可写 |
| SSH 连不上 22 | 用 1Panel 网页终端 / 安全组放行 / VPN |

---

## 8. 标准发版检查单（可复制）

```text
[ ] 变更说明：________________________________
[ ] 分支/提交：________________________________
[ ] 本地后端构建成功（JDK17）
[ ] 本地前端 build:prod 成功
[ ] 服务器已备份 jar + dist → /data/hdd/backup/<TS>
[ ] 已上传并替换产物（modules 已排除/保留）
[ ] 后端已重启且 status active
[ ] 登录 / getInfo / 关键页抽检通过
[ ] （可选）warm-flow / 构建服务 / Octop 抽检通过
[ ] 发版记录已登记（时间、操作人、回滚点）
```

---

## 附录 A：Octop（同机但独立发布）

Octop **不是** `/data/hdd` 发版流程：

| 项 | 值 |
|---|---|
| 目录 | `/opt/octop`（应用），数据常在 `/opt/octop/data` |
| 服务 | `octop.service`（systemd） |
| 端口 | `8088` |
| 典型动作 | 打包同步 → `systemctl restart octop` → 健康检查 |

SSO / DSH 适配器配置变更需单独备份（历史备份目录示例：`/root/deploy-backups/`）。

---

## 附录 B：1Panel 静态站路径对照（历史/并存）

部分文档与 compose 仍使用 1Panel 站点路径：

| 用途 | 路径 |
|---|---|
| 前端站点根 | `/opt/1panel/www/sites/huidiandian-ui/index` |
| 低代码 modules | `/opt/1panel/www/sites/huidiandian-ui/index/modules` |
| 站点 conf 样例 | `huidiandian-ui/deploy/1panel-huidiandian-ui.conf` |
| 上传目录（历史） | `/opt/huidiandian/uploadPath` |
| 进程托管（历史） | 1Panel → Supervisor → `huidiandian-admin` |

**发版前在 119 上执行一次核对，以实际在用路径为准：**

```bash
ls -ld /data/hdd /opt/1panel/www/sites/huidiandian-ui/index 2>/dev/null
readlink -f /data/hdd/huidiandian-ui/dist 2>/dev/null
ps -ef | grep -E 'huidiandian-admin.jar|JeecgSystemApplication' | grep -v grep
systemctl list-units --type=service | grep -iE 'hdd|huidiandian|octop'
```

若发现现网已切回纯 1Panel 目录，将本 SOP 第 3～4 节路径替换为附录 B 即可，步骤顺序不变。

---

## 附录 C：仓库内相关文件

| 文件 | 用途 |
|---|---|
| `hdd.sh` | jar 启停脚本（start/stop/restart/status） |
| `Dockerfile.backend` | 后端镜像构建参考 |
| `huidiandian-ui/.env.production` | 生产前端环境变量 |
| `huidiandian-ui/deploy/1panel-huidiandian-ui.conf` | Nginx 站点配置样例 |
| `huidiandian-ui/nginx.conf` | 容器部署 Nginx 参考 |
| `lowcode-build-service/docker-compose.yml` | 构建服务与 modules 挂载 |
| `deploy/ai-agent/README.md` | AI Agent / LiteLLM 部署（可选） |
| `doc/ops/cluster-ops-manual.md` | 集群模式运维（多节点时再读） |
