import os
from alibabacloud_avatar20220130.client import Client
from alibabacloud_tea_openapi import models as open_api_models
from alibabacloud_avatar20220130 import models as avatar_20220130_models
from alibabacloud_tea_util import models as util_models

def check_permission():
    config = open_api_models.Config(
        access_key_id='LTAI5t8vV9QohLMyYHCtfGaB',
        access_key_secret='wQ5zSPt5DpQpr35m7dLPysrm23VpPP'
    )
    # 尝试访问张家口地域
    config.endpoint = 'avatar.cn-zhangjiakou.aliyuncs.com'
    client = Client(config)
    
    get_video_task_info_request = avatar_20220130_models.GetVideoTaskInfoRequest(
        tenant_id=32194,
        app=avatar_20220130_models.GetVideoTaskInfoRequestApp(
            app_id='3d71xe4472'
        ),
        task_uuid='non-existent-uuid'
    )
    runtime = util_models.RuntimeOptions()
    try:
        print("正在尝试访问阿里云数字人 (cn-zhangjiakou)...")
        response = client.get_video_task_info_with_options(get_video_task_info_request, runtime)
        print("请求成功 (这说明权限配置基本正确):")
        import json
        print(json.dumps(response.to_map(), indent=2, ensure_ascii=False))
    except Exception as error:
        print("请求失败:")
        if hasattr(error, 'code'):
            print(f"错误代码: {error.code}")
        if hasattr(error, 'message'):
            print(f"错误信息: {error.message}")
        if hasattr(error, 'data'):
             print(f"详细信息: {error.data}")

if __name__ == '__main__':
    check_permission()
