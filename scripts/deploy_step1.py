import paramiko
import time

ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('119.45.33.81', 22, 'root', 'beijing010_A', timeout=15)

def run_cmd(cmd, timeout=300):
    print(f"\n>>> EXEC: {cmd}")
    stdin, stdout, stderr = ssh.exec_command(cmd, timeout=timeout)
    while not stdout.channel.exit_status_ready():
        time.sleep(1)
    out = stdout.read().decode('utf-8', errors='ignore')
    err = stderr.read().decode('utf-8', errors='ignore')
    if out:
        print(out)
    if err:
        print("ERR:", err)
    rc = stdout.channel.recv_exit_status()
    print(f"EXIT CODE: {rc}")
    return rc, out, err

# 1. 检查并拉取最新代码
run_cmd("cd /data/workspace/base-ry && git stash && git pull origin dev")

# 2. 检查服务器 Java 版本与 Maven
run_cmd("java -version && mvn -version")

ssh.close()
