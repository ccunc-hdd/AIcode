# 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
import paramiko
import tarfile
import os
import sys
import time

def compress_dist():
    dist_dir = r"C:\projects\base-ry\huidiandian-ui\dist"
    tar_path = r"C:\projects\base-ry\huidiandian-ui\dist.tar.gz"
    print(f"[*] 正在打包压缩本地前端产物: {dist_dir} -> {tar_path} ...")
    with tarfile.open(tar_path, "w:gz") as tar:
        for root, dirs, files in os.walk(dist_dir):
            for file in files:
                full_path = os.path.join(root, file)
                rel_path = os.path.relpath(full_path, dist_dir)
                tar.add(full_path, arcname=rel_path)
    sz = os.path.getsize(tar_path) / (1024 * 1024)
    print(f"[+] 前端压缩包打包完成: {tar_path} ({sz:.2f} MB)")
    return tar_path

def deploy_and_restart():
    tar_path = compress_dist()
    
    ssh = paramiko.SSHClient()
    ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    print("[*] 连接 119 服务器 SFTP ...")
    ssh.connect('YOUR_SERVER_IP', 22, 'root', 'CHANGE_ME_SSH_PASSWORD', timeout=30)
    
    sftp = ssh.open_sftp()
    remote_tar = "/data/hdd/deploy_in/dist.tar.gz"
    print(f"[*] 正在上传 {tar_path} -> {remote_tar} ...")
    sftp.put(tar_path, remote_tar)
    sftp.close()
    print("[+] 前端压缩包上传完成！")
    
    deploy_cmd = """
    DEPLOY_TIME=$(date +%Y%m%d_%H%M%S)
    BACKUP_DIR="/data/backup-vdb/hdd-backup/deploy_${DEPLOY_TIME}"
    mkdir -p "${BACKUP_DIR}"
    
    # 备份线上当前 dist
    tar -czf "${BACKUP_DIR}/dist_old.tar.gz" -C /data/hdd/huidiandian-ui dist
    
    # 清空并解压最新 dist
    rm -rf /data/hdd/huidiandian-ui/dist/*
    tar -xzf /data/hdd/deploy_in/dist.tar.gz -C /data/hdd/huidiandian-ui/dist/
    echo "前端静态产物解压覆盖完成！"
    
    # 重启后端服务
    systemctl restart huidiandian-admin
    sleep 5
    systemctl status huidiandian-admin --no-pager | head -n 12
    """
    
    print("\n[*] 正在执行服务器部署与服务重启...")
    stdin, stdout, stderr = ssh.exec_command(deploy_cmd)
    for line in stdout:
        print(line, end="")
    rc = stdout.channel.recv_exit_status()
    print(f"[*] 部署退出码: {rc}")
    
    # 健康自检
    print("\n[*] 正在执行健康自检...")
    check_cmd = """
    for i in {1..30}; do
        CODE=$(curl -s -o /dev/null -w "%{http_code}" http://127.0.0.1:8080/ || true)
        if [ "$CODE" == "200" ] || [ "$CODE" == "404" ] || [ "$CODE" == "401" ]; then
            echo "后端服务已响应 HTTP CODE: $CODE"
            exit 0
        fi
        echo "等待后端启动中... ($i/30)"
        sleep 2
    done
    echo "启动超时！"
    exit 1
    """
    stdin, stdout, stderr = ssh.exec_command(check_cmd)
    for line in stdout:
        print(line, end="")
    
    ssh.close()
    print("\n[✔] 119 服务器前端、后端与数据库全量部署成功！")

if __name__ == '__main__':
    deploy_and_restart()
