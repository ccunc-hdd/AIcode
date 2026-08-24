#!/usr/bin/env python3
# /opt/tools/ask_user.py
import sys
import os
import json
import time
import argparse
import requests


def parse_options(options_str):
    if not options_str:
        return []
    options_str = options_str.strip()
    # 1. 尝试直接标准 JSON 解析
    try:
        res = json.loads(options_str)
        if isinstance(res, list):
            return res
    except Exception:
        pass

    # 2. 尝试单引号替换为双引号解析
    if options_str.startswith("[") and options_str.endswith("]"):
        try:
            fixed = options_str.replace("'", '"')
            res = json.loads(fixed)
            if isinstance(res, list):
                return res
        except Exception:
            pass
        options_str = options_str[1:-1]

    # 3. 回退为按逗号拆分并剥离两侧引号
    return [opt.strip().strip("'").strip('"') for opt in options_str.split(",") if opt.strip()]


def main():
    parser = argparse.ArgumentParser(description="向前端用户提出确认或选择")
    # taskId 由 Java 侧 docker run -e AGENT_TASK_ID 注入，提示词中无需再传
    parser.add_argument("--task-id", default=os.environ.get("AGENT_TASK_ID", ""), help="任务 ID")
    parser.add_argument("--question", required=True, help="问题内容")
    parser.add_argument("--type", default="select", choices=["select", "multi_select", "confirm", "text"], help="问题类型")
    parser.add_argument("--options", default="[]", help="选项列表 (JSON 格式或逗号分隔)")
    parser.add_argument("--timeout", type=int, default=300, help="等待超时时间(秒)")
    args = parser.parse_args()

    if not args.task_id:
        print("Error: 缺少 AGENT_TASK_ID 环境变量或 --task-id 参数", file=sys.stderr)
        sys.exit(1)

    backend_url = os.environ.get("JAVA_BACKEND_URL", "http://host.docker.internal:8080")
    ask_api = f"{backend_url}/api/agent/internal/ask"
    # 内部接口共享令牌：容器启动时由 compose 注入，缺失即视为配置错误直接失败
    token = os.environ.get("AGENT_INTERNAL_TOKEN", "")
    if not token:
        print("Error: 缺少 AGENT_INTERNAL_TOKEN 环境变量", file=sys.stderr)
        sys.exit(1)
    headers = {"X-Agent-Internal-Token": token}

    payload = {
        "taskId": args.task_id,
        "question": args.question,
        "type": args.type,
        "options": parse_options(args.options),
        "timeoutSeconds": args.timeout
    }

    try:
        resp = requests.post(ask_api, json=payload, headers=headers, timeout=10)
        res_data = resp.json()
        if res_data.get("code") != 200:
            print(f"Error: {res_data.get('msg')}", file=sys.stderr)
            sys.exit(1)

        question_id = res_data["data"]["questionId"]
        poll_api = f"{backend_url}/api/agent/internal/answer/{args.task_id}/{question_id}"

        start_time = time.time()
        while time.time() - start_time < args.timeout:
            ans_resp = requests.get(poll_api, headers=headers, timeout=10).json()
            if ans_resp.get("code") == 200 and ans_resp.get("data") is not None:
                print(json.dumps(ans_resp["data"], ensure_ascii=False))
                sys.exit(0)
            time.sleep(2)

        # 超时前再拉一次，避免与用户提交踩点竞态
        last_resp = requests.get(poll_api, headers=headers, timeout=10).json()
        if last_resp.get("code") == 200 and last_resp.get("data") is not None:
            print(json.dumps(last_resp["data"], ensure_ascii=False))
            sys.exit(0)

        try:
            expire_api = f"{backend_url}/api/agent/internal/expire/{args.task_id}/{question_id}"
            requests.post(expire_api, headers=headers, timeout=10)
        except Exception:
            pass
        print("Error: 等待用户输入超时", file=sys.stderr)
        sys.exit(2)
    except Exception as e:
        print(f"交互异常: {str(e)}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    main()
