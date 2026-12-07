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

# 1. 后端构建
run_cmd("cd /data/workspace/base-ry && mvn clean package -DskipTests", "后端 Maven 构建")

# 2. 备份旧 Jar 并替换为新 Jar
run_cmd("""
DEPLOY_TIME=$(date +%Y%m%d_%H%M%S)
mkdir -p /data/backup-vdb/hdd-backup/deploy_${DEPLOY_TIME}
cp /data/hdd/huidiandian-admin/target/huidiandian-admin.jar /data/backup-vdb/hdd-backup/deploy_${DEPLOY_TIME}/
cp /data/workspace/base-ry/huidiandian-admin/target/huidiandian-admin.jar /data/hdd/huidiandian-admin/target/
echo "Jar 替换成功: /data/hdd/huidiandian-admin/target/huidiandian-admin.jar"
""", "替换后端 Jar 包")

ssh.close()
