# 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
import paramiko
import time

ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('YOUR_SERVER_IP', 22, 'root', 'CHANGE_ME_SSH_PASSWORD', timeout=15)

def run_cmd(cmd, desc=""):
    print(f"\n=================== [{desc}] ===================")
    stdin, stdout, stderr = ssh.exec_command(cmd)
    out = stdout.read().decode('utf-8', errors='ignore')
    err = stderr.read().decode('utf-8', errors='ignore')
    rc = stdout.channel.recv_exit_status()
    if out:
        print(out)
    if err and rc != 0:
        print("STDERR:\n", err)
    if rc != 0:
        raise Exception(f"[{desc}] 失败，状态码: {rc}")
    print(f"[{desc}] 成功完成！")

# 1. 重启服务
run_cmd("systemctl restart huidiandian-admin && sleep 5 && systemctl status huidiandian-admin --no-pager | head -n 15", "重启 huidiandian-admin 服务")

# 2. 健康检查
run_cmd("""
for i in {1..30}; do
    CODE=$(curl -s -o /dev/null -w "%{http_code}" http://127.0.0.1:8080/ || true)
    if [ "$CODE" == "200" ] || [ "$CODE" == "404" ] || [ "$CODE" == "401" ]; then
        echo "后端已就绪！HTTP 响应状态码: $CODE"
        exit 0
    fi
    echo "后端启动中 ($i/30)..."
    sleep 3
done
echo "后端启动超时！"
exit 1
""", "后端健康自检")

ssh.close()
