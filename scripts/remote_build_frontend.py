# 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
import paramiko
import sys

ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('YOUR_SERVER_IP', 22, 'root', 'CHANGE_ME_SSH_PASSWORD', timeout=15)

def run_cmd(cmd, desc=""):
    print(f"\n=================== [{desc}] ===================")
    stdin, stdout, stderr = ssh.exec_command(cmd)
    for line in iter(stdout.readline, ""):
        print(line, end="")
        sys.stdout.flush()
    rc = stdout.channel.recv_exit_status()
    err = stderr.read().decode('utf-8', errors='ignore')
    if err and rc != 0:
        print("STDERR:\n", err)
    if rc != 0:
        raise Exception(f"[{desc}] 失败，状态码: {rc}")
    print(f"[{desc}] 成功完成！")

# 1. 前端构建
run_cmd("cd /data/workspace/base-ry/huidiandian-ui && pnpm run build:prod", "前端 pnpm 构建")

# 2. 备份旧 dist 并覆盖为新 dist
run_cmd("""
DEPLOY_TIME=$(date +%Y%m%d_%H%M%S)
mkdir -p /data/backup-vdb/hdd-backup/deploy_${DEPLOY_TIME}
tar -czf /data/backup-vdb/hdd-backup/deploy_${DEPLOY_TIME}/dist_backup.tar.gz -C /data/hdd/huidiandian-ui dist
rm -rf /data/hdd/huidiandian-ui/dist/*
cp -r /data/workspace/base-ry/huidiandian-ui/dist/* /data/hdd/huidiandian-ui/dist/
echo "前端静态产物覆盖成功: /data/hdd/huidiandian-ui/dist/"
""", "发布前端 Dist")

ssh.close()
