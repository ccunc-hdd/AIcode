import json
import requests
import pymysql

LOCAL_DB = {
    'host': '127.0.0.1',
    'port': 3306,
    'user': 'root',
    'password': 'root',
    'database': 'base-ry',
    'charset': 'utf8mb4'
}

BASE_URL = 'http://127.0.0.1:8080'

def get_token():
    res = requests.post(f"{BASE_URL}/login", json={'username': 'admin', 'password': 'admin123', 'code': '', 'uuid': ''})
    res_json = res.json()
    if res_json.get('code') != 200:
        raise Exception(f"登录失败: {res_json}")
    return res_json.get('access_token')

def setup_data_service():
    """注册列表页专用的低代码数据服务（支持动态条件检索）"""
    conn = pymysql.connect(**LOCAL_DB)
    with conn.cursor() as cur:
        cur.execute("SELECT id FROM sys_lc_data_service WHERE code = 'ds_star_evaluation_list'")
        row = cur.fetchone()
        sql = """SELECT 
            id, 
            title, 
            star_level, 
            score, 
            category, 
            priority, 
            summary, 
            is_active, 
            progress, 
            theme_color, 
            record_date, 
            create_time 
        FROM lc_test 
        WHERE del_flag = '0' 
          AND (:title IS NULL OR :title = '' OR title LIKE CONCAT('%', :title, '%'))
          AND (:category IS NULL OR :category = '' OR category = :category)
          AND (:star_level IS NULL OR :star_level = '' OR star_level = :star_level)
        ORDER BY create_time DESC"""
        
        req_params = json.dumps([
            {"name": "title", "type": "String", "required": False},
            {"name": "category", "type": "String", "required": False},
            {"name": "star_level", "type": "String", "required": False}
        ])
        
        if not row:
            insert_sql = """
            INSERT INTO sys_lc_data_service
            (id, name, code, type, model_id, custom_sql, req_params_json, res_params_json, status, is_cache, create_by, create_time, del_flag, remark)
            VALUES
            (FLOOR(100000000000000000 + RAND() * 899999999999999999), '星级评审数据列表服务', 'ds_star_evaluation_list', '2', 300865563570343936, %s, %s, '[]', '0', '0', 'admin', NOW(), '0', '可视化星级评审列表专用')
            """
            cur.execute(insert_sql, (sql, req_params))
            print("Successfully registered data service: ds_star_evaluation_list")
        else:
            cur.execute("UPDATE sys_lc_data_service SET custom_sql = %s, req_params_json = %s WHERE code = 'ds_star_evaluation_list'", (sql, req_params))
            print("Successfully updated data service: ds_star_evaluation_list")
        conn.commit()
    conn.close()

    try:
        import redis
        r = redis.Redis(host='127.0.0.1', port=6379)
        keys = r.keys('*data_service*') + r.keys('*ds_star*') + r.keys('*lcDataServiceCode*')
        for k in keys:
            r.delete(k)
        print("Cleared data service Redis cache")
    except Exception as e:
        print("Redis cache clear note:", e)

def build_star_form_config():
    """构建表单内容页配置（覆盖全矩阵表单星组件与输入选择组件）"""
    return {
        "html": [
            {
                "id": "c_alert_form",
                "displayType": "alert",
                "nameDisplay": "表单星组件操作提示",
                "span": 24,
                "w": 24,
                "props": {
                    "title": "【星级评审表单内容页】支持表单星组件（Rate）、多维表单型控件的动态录入、验证与更新回显",
                    "type": "info"
                }
            },
            {
                "id": "c_star_level",
                "displayType": "rate",
                "name": "star_level",
                "columnName": "star_level",
                "nameDisplay": "综合评审星级",
                "span": 12,
                "w": 12,
                "required": 1,
                "props": {
                    "max": 5,
                    "allowHalf": True,
                    "showScore": True,
                    "showText": True
                }
            },
            {
                "id": "c_title",
                "displayType": "input",
                "name": "title",
                "columnName": "title",
                "nameDisplay": "评审项目名称",
                "placeholder": "请输入评审申报项目标题",
                "span": 12,
                "w": 12,
                "required": 1
            },
            {
                "id": "c_category",
                "displayType": "select",
                "name": "category",
                "columnName": "category",
                "nameDisplay": "业务评审分类",
                "span": 12,
                "w": 12,
                "optionsArray": [
                    {"label": "五星级卓越示范项目", "value": "五星标杆"},
                    {"label": "四星级重点扶持项目", "value": "四星培育"},
                    {"label": "三星级常规达标项目", "value": "三星达标"}
                ]
            },
            {
                "id": "c_score",
                "displayType": "input-number",
                "name": "score",
                "columnName": "score",
                "nameDisplay": "评审数值得分",
                "span": 12,
                "w": 12,
                "defaultValue": 95
            },
            {
                "id": "c_priority",
                "displayType": "radio",
                "name": "priority",
                "columnName": "priority",
                "nameDisplay": "项目优先级",
                "span": 12,
                "w": 12,
                "optionsArray": [
                    {"label": "特级加急", "value": "1"},
                    {"label": "重点关注", "value": "2"},
                    {"label": "常规流转", "value": "3"}
                ]
            },
            {
                "id": "c_is_active",
                "displayType": "switch",
                "name": "is_active",
                "columnName": "is_active",
                "nameDisplay": "生效发布状态",
                "span": 12,
                "w": 12,
                "defaultValue": True
            },
            {
                "id": "c_progress",
                "displayType": "slider",
                "name": "progress",
                "columnName": "progress",
                "nameDisplay": "实施完成进度(%)",
                "span": 12,
                "w": 12,
                "defaultValue": 85
            },
            {
                "id": "c_theme_color",
                "displayType": "color-picker",
                "name": "theme_color",
                "columnName": "theme_color",
                "nameDisplay": "星标主题色",
                "span": 12,
                "w": 12,
                "defaultValue": "#409EFF"
            },
            {
                "id": "c_record_date",
                "displayType": "date-picker",
                "name": "record_date",
                "columnName": "record_date",
                "nameDisplay": "评审登记日期",
                "span": 12,
                "w": 12
            },
            {
                "id": "c_summary",
                "displayType": "textarea",
                "name": "summary",
                "columnName": "summary",
                "nameDisplay": "评审专家综合意见",
                "placeholder": "请输入评审专家的详细综合评语和整改建议",
                "span": 24,
                "w": 24
            },
            {
                "id": "c_btns",
                "displayType": "buttons",
                "span": 24,
                "w": 24,
                "props": {
                    "align": "center",
                    "btnList": [
                        {
                            "text": "保存提交评审",
                            "type": "primary",
                            "action": "submit",
                            "submitTargetTable": "lc_test",
                            "submitSuccessAction": "back"
                        },
                        {
                            "text": "重置填写",
                            "type": "default",
                            "action": "reset",
                            "needConfirm": True
                        },
                        {
                            "text": "返回列表页",
                            "type": "info",
                            "action": "link",
                            "linkUrl": "/dynamic/lc_test/v_star_list"
                        }
                    ]
                }
            }
        ],
        "form": {
            "tableName": "lc_test",
            "moduleId": "300865563570343936"
        }
    }

def build_star_list_config():
    """构建列表页配置（指标卡、新增跳转按钮、数据列表、行编辑/删除/查看）"""
    return {
        "html": [
            {
                "id": "c_alert_list",
                "displayType": "alert",
                "nameDisplay": "评审列表通告",
                "span": 24,
                "w": 24,
                "props": {
                    "title": "【星级评审管理中心】基于可视化设计器配置，实现对评审表的实时查询、指标卡统计、新增跳转、编辑详情与删除操作",
                    "type": "success"
                }
            },
            {
                "id": "c_matrix_total",
                "displayType": "matrix",
                "nameDisplay": "评审总记录数",
                "span": 8,
                "w": 8,
                "props": {
                    "title": "评审申报总记录",
                    "value": "26",
                    "unit": "条",
                    "color": "#1d4ed8",
                    "bgColor": "#eff6ff"
                }
            },
            {
                "id": "c_matrix_five_star",
                "displayType": "matrix",
                "nameDisplay": "五星示范项目",
                "span": 8,
                "w": 8,
                "props": {
                    "title": "五星卓越标杆",
                    "value": "18",
                    "unit": "项",
                    "color": "#059669",
                    "bgColor": "#f0fdf4"
                }
            },
            {
                "id": "c_matrix_avg_score",
                "displayType": "matrix",
                "nameDisplay": "平均打分",
                "span": 8,
                "w": 8,
                "props": {
                    "title": "平均评审得分",
                    "value": "95.8",
                    "unit": "分",
                    "color": "#d97706",
                    "bgColor": "#fffbeb"
                }
            },
            {
                "id": "c_query_divider",
                "displayType": "divider",
                "span": 24,
                "w": 24,
                "props": {
                    "title": "数据检索筛选（查询体）"
                }
            },
            {
                "id": "c_query_title",
                "displayType": "input",
                "name": "title",
                "columnName": "title",
                "nameDisplay": "项目名称",
                "placeholder": "请输入申报项目名称",
                "span": 6,
                "w": 6
            },
            {
                "id": "c_query_star",
                "displayType": "select",
                "name": "star_level",
                "columnName": "star_level",
                "nameDisplay": "评审星级",
                "placeholder": "全部星级",
                "span": 6,
                "w": 6,
                "options": [
                    {"label": "全部星级", "value": ""},
                    {"label": "五星 ★★★★★", "value": "5"},
                    {"label": "四星 ★★★★", "value": "4"},
                    {"label": "三星 ★★★", "value": "3"}
                ]
            },
            {
                "id": "c_query_category",
                "displayType": "select",
                "name": "category",
                "columnName": "category",
                "nameDisplay": "业务分类",
                "placeholder": "全部类别",
                "span": 6,
                "w": 6,
                "options": [
                    {"label": "全部类别", "value": ""},
                    {"label": "五星标杆", "value": "五星标杆"},
                    {"label": "四星培育", "value": "四星培育"},
                    {"label": "三星达标", "value": "三星达标"}
                ]
            },
            {
                "id": "c_query_btns",
                "displayType": "buttons",
                "span": 6,
                "w": 6,
                "props": {
                    "align": "flex-start",
                    "btnList": [
                        {
                            "text": "查询",
                            "type": "primary",
                            "icon": "Search",
                            "action": "search",
                            "targetListId": "c_datalist_table"
                        },
                        {
                            "text": "重置",
                            "type": "default",
                            "icon": "Refresh",
                            "action": "resetQuery",
                            "targetListId": "c_datalist_table"
                        }
                    ]
                }
            },
            {
                "id": "c_action_bar",
                "displayType": "buttons",
                "span": 24,
                "w": 24,
                "props": {
                    "align": "flex-start",
                    "btnList": [
                        {
                            "text": "新增星级评审",
                            "type": "primary",
                            "icon": "Plus",
                            "action": "link",
                            "linkUrl": "/dynamic/lc_test/v_star_form"
                        },
                        {
                            "text": "刷新列表",
                            "type": "default",
                            "icon": "Refresh",
                            "action": "custom",
                            "customScript": "if (typeof dataListRef_c_datalist_table !== 'undefined' && dataListRef_c_datalist_table.value) { dataListRef_c_datalist_table.value.refresh(); }\nElMessage.success('已刷新最新评审数据');"
                        }
                    ]
                }
            },
            {
                "id": "c_datalist_table",
                "displayType": "datalist",
                "nameDisplay": "星级评审明细数据表",
                "span": 24,
                "w": 24,
                "props": {
                    "title": "星级评审明细列表（支持增删改查交互）",
                    "listStyle": "table",
                    "height": 450,
                    "serviceCode": "ds_star_evaluation_list",
                    "showActions": True,
                    "editRoute": "/dynamic/lc_test/v_star_form",
                    "tableName": "lc_test",
                    "columns": [
                        {"field": "id", "label": "评审ID", "width": 180},
                        {"field": "title", "label": "项目名称", "width": 200},
                        {"field": "star_level", "label": "综合星级", "width": 160, "type": "rate"},
                        {"field": "score", "label": "数值评分", "width": 110},
                        {"field": "category", "label": "评审分类", "width": 140},
                        {"field": "priority", "label": "重要程度", "width": 110},
                        {"field": "summary", "label": "评审意见", "width": 240},
                        {"field": "create_time", "label": "申报时间", "width": 170}
                    ]
                }
            }
        ],
        "form": {
            "tableName": "lc_test",
            "moduleId": "300865563570343936",
            "onloadJs": "console.log('星级评审管理列表已装载');"
        }
    }

def main():
    token = get_token()
    headers = {'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json'}
    print("1. 获取管理员 Token 成功!")

    # 1. 注册数据服务
    setup_data_service()

    # 2. 保存并编译表单内容页
    form_dto = {
        "id": "vis_star_evaluation_form",
        "name": "星级评审表单详情",
        "pageName": "v_star_form.vue",
        "moduleId": "300865563570343936",
        "configs": json.dumps(build_star_form_config(), ensure_ascii=False)
    }
    save_res = requests.post(f"{BASE_URL}/api/visualization/template/save", json=form_dto, headers=headers).json()
    print("2.1 保存表单内容页模板结果:", save_res)

    compile_res = requests.post(f"{BASE_URL}/api/visualization/template/compile/vis_star_evaluation_form", headers=headers).json()
    print("2.2 在线编译表单内容页结果:", compile_res.get('msg'), "RoutePath:", compile_res.get('routePath'), "Version:", compile_res.get('version'))

    # 3. 保存并编译列表页
    list_dto = {
        "id": "vis_star_evaluation_list",
        "name": "星级评审管理列表",
        "pageName": "v_star_list.vue",
        "moduleId": "300865563570343936",
        "configs": json.dumps(build_star_list_config(), ensure_ascii=False)
    }
    save_list_res = requests.post(f"{BASE_URL}/api/visualization/template/save", json=list_dto, headers=headers).json()
    print("3.1 保存列表页模板结果:", save_list_res)

    compile_list_res = requests.post(f"{BASE_URL}/api/visualization/template/compile/vis_star_evaluation_list", headers=headers).json()
    print("3.2 在线编译列表页结果:", compile_list_res.get('msg'), "RoutePath:", compile_list_res.get('routePath'), "Version:", compile_list_res.get('version'))

    # 4. 执行对表的增删改查（CRUD）测试
    print("\n========== 开始对表 lc_test 执行增删改查全闭环验证 ==========")
    
    # 4.1 新增（Create）
    create_body = {
        "title": "智慧城市交通大脑五星示范工程",
        "star_level": 5,
        "score": 98.5,
        "category": "五星标杆",
        "priority": "1",
        "is_active": "1",
        "progress": 90,
        "theme_color": "#67C23A",
        "summary": "该项目在多模态实时信控和全息路口感知技术上取得重大突破，专家一致评审推荐为五星级标杆示范项目。"
    }
    create_res = requests.post(f"{BASE_URL}/lowCode/data/lc_test", json=create_body, headers=headers).json()
    print("4.1 【增】新增记录结果:", create_res)
    record_id = create_res.get('data')
    assert record_id is not None, "新增失败，未获取到主键 ID"

    # 4.2 查询单条（Retrieve Detail）
    get_res = requests.get(f"{BASE_URL}/lowCode/data/lc_test/{record_id}", headers=headers).json()
    record = get_res.get('data')
    print("4.2.1 【查】单条记录详情:", record.get('id'), record.get('title'), "星级:", record.get('star_level'), "评分:", record.get('score'))
    assert int(record.get('star_level')) == 5, "星级字段回显不正确"

    # 4.2 查询数据服务列表（Retrieve List）
    ds_res = requests.get(f"{BASE_URL}/api/lc/data-service/ds_star_evaluation_list", headers=headers).json()
    ds_rows = ds_res.get('data', [])
    print("4.2.2 【查】数据服务查询列表结果，总记录数:", len(ds_rows))
    assert any(str(r.get('id')) == str(record_id) for r in ds_rows), "列表中未检索到新增的数据"

    # 4.3 修改（Update）
    update_body = {
        "id": record_id,
        "title": "【修订版】智慧城市交通大脑五星示范工程(终审升级)",
        "star_level": 5,
        "score": 99.8,
        "summary": "经终审专家联合复核，项目核心算法指标领先业界30%，全面通过最终评审。"
    }
    update_res = requests.post(f"{BASE_URL}/lowCode/data/lc_test", json=update_body, headers=headers).json()
    print("4.3 【改】修改记录结果:", update_res)

    # 再次查询验证修改结果
    verify_res = requests.get(f"{BASE_URL}/lowCode/data/lc_test/{record_id}", headers=headers).json()
    verify_record = verify_res.get('data')
    print("4.3.1 【改后查验】当前标题:", verify_record.get('title'), "评分:", verify_record.get('score'))
    assert "【修订版】" in verify_record.get('title'), "修改未能成功保存"

    # 4.4 删除（Delete）
    delete_res = requests.delete(f"{BASE_URL}/lowCode/data/lc_test/{record_id}", headers=headers).json()
    print("4.4 【删】删除记录结果:", delete_res)

    # 验证删除后无法查出或已逻辑删除
    after_del_res = requests.get(f"{BASE_URL}/lowCode/data/lc_test/{record_id}", headers=headers).json()
    print("4.4.1 【删后查验】详情响应:", after_del_res.get('data'))
    assert after_del_res.get('data') is None or after_del_res.get('data', {}).get('del_flag') == '1', "删除校验不通过"

    print("\n========== 恭喜！可视化列表页与表单内容页配置与增删改查验证全部通过！ ==========")

if __name__ == '__main__':
    main()
