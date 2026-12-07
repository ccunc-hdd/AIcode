# 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
import json
import requests
import pymysql
import subprocess
import os
import sys

LOCAL_DB = {
    'host': '127.0.0.1',
    'port': 3306,
    'user': 'root',
    'password': 'root',
    'database': 'db_fw80be',
    'charset': 'utf8mb4'
}

REMOTE_HOST = 'YOUR_SERVER_IP'

def get_token():
    res = requests.post('http://127.0.0.1:8080/login', json={'username': 'admin', 'password': 'admin123', 'code': '', 'uuid': ''})
    res_json = res.json()
    if res_json.get('code') != 200:
        raise Exception(f"登录失败: {res_json}")
    return res_json.get('access_token')

def build_annual_plan_portal_config():
    """1. 年度培训计划门户页面配置"""
    html = [
        {
            "id": "c_portal_alert_01",
            "nameDisplay": "全景门户通告",
            "displayType": "alert",
            "span": 24,
            "w": 24,
            "props": {
                "title": "【2026年度培训计划全景门户】欢迎进入高研院教育培训规划调度中心，提供培训需求申报、专家评审论证、年度立项审批与经费预算执行的全程数字化支持。",
                "type": "info",
                "effect": "light",
                "closable": True,
                "showIcon": True
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_portal_matrix_01",
            "nameDisplay": "年度申报项目总数",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "年度申报计划总数",
                "value": "28",
                "unit": "项",
                "color": "#1890ff",
                "bgColor": "#eff6ff",
                "dataSourceMode": "service",
                "serviceCode": "edu_desk_metrics",
                "serviceName": "教务待办指标卡",
                "valueField": "pending_plan"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_portal_matrix_02",
            "nameDisplay": "计划年度总预算",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "年度规划总预算",
                "value": "368.5",
                "unit": "万元",
                "color": "#059669",
                "bgColor": "#f0fdf4",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_portal_matrix_03",
            "nameDisplay": "计划覆盖学员规模",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "覆盖在训学员规模",
                "value": "1260",
                "unit": "人次",
                "color": "#7c3aed",
                "bgColor": "#faf5ff",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_portal_matrix_04",
            "nameDisplay": "已立项执行率",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "立项审批通过率",
                "value": "82.5",
                "unit": "%",
                "color": "#ea580c",
                "bgColor": "#fff7ed",
                "dataSourceMode": "service",
                "serviceCode": "edu_desk_metrics",
                "serviceName": "教务待办指标卡",
                "valueField": "abnormal"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_portal_divider_01",
            "nameDisplay": "分割线",
            "displayType": "divider",
            "span": 24,
            "w": 24,
            "props": {"title": "年度培训规划全景与统筹看板"}
        },
        {
            "id": "c_portal_cards_left",
            "nameDisplay": "快速申报通道",
            "displayType": "cards",
            "span": 14,
            "w": 14,
            "props": {
                "header": "年度培训计划申报快捷通道",
                "shadow": "hover"
            },
            "children": [
                {
                    "id": "c_p_input_title",
                    "nameDisplay": "计划全称",
                    "displayType": "input",
                    "columnName": "title",
                    "span": 24,
                    "w": 24,
                    "placeholder": "请输入培训项目全称，如：2026年度数字化骨干能力进阶研修营",
                    "required": 1
                },
                {
                    "id": "c_p_select_year",
                    "nameDisplay": "计划年度",
                    "displayType": "select",
                    "columnName": "plan_year",
                    "span": 12,
                    "w": 12,
                    "defaultValue": "2026",
                    "optionsArray": [
                        {"label": "2026年度", "value": "2026"},
                        {"label": "2027年度", "value": "2027"},
                        {"label": "2028年度", "value": "2028"}
                    ]
                },
                {
                    "id": "c_p_select_type",
                    "nameDisplay": "计划类别",
                    "displayType": "select",
                    "columnName": "plan_type",
                    "span": 12,
                    "w": 12,
                    "defaultValue": "1",
                    "optionsArray": [
                        {"label": "专业技能提升", "value": "1"},
                        {"label": "管理干部领导力", "value": "2"},
                        {"label": "新员工入职培训", "value": "3"},
                        {"label": "安全与合规认证", "value": "4"}
                    ]
                },
                {
                    "id": "c_p_input_budget",
                    "nameDisplay": "规划预算(万元)",
                    "displayType": "input-number",
                    "columnName": "budget_amount",
                    "span": 12,
                    "w": 12,
                    "defaultValue": 25.0
                },
                {
                    "id": "c_p_relate_leader",
                    "nameDisplay": "项目负责人",
                    "displayType": "relate-user",
                    "columnName": "leader_user",
                    "span": 12,
                    "w": 12,
                    "placeholder": "请指派培训项目负责人"
                },
                {
                    "id": "c_p_date_start",
                    "nameDisplay": "拟定开始日期",
                    "displayType": "date-picker",
                    "columnName": "plan_start_date",
                    "span": 12,
                    "w": 12,
                    "placeholder": "选择计划开始日期"
                },
                {
                    "id": "c_p_date_end",
                    "nameDisplay": "拟定结束日期",
                    "displayType": "date-picker",
                    "columnName": "plan_end_date",
                    "span": 12,
                    "w": 12,
                    "placeholder": "选择计划结束日期"
                },
                {
                    "id": "c_p_textarea_goal",
                    "nameDisplay": "预期培养目标",
                    "displayType": "textarea",
                    "columnName": "expect_goal",
                    "span": 24,
                    "w": 24,
                    "placeholder": "请简述项目培养目标、受众规模与结项考核标准"
                },
                {
                    "id": "c_p_buttons_action",
                    "nameDisplay": "操作按钮组",
                    "displayType": "buttons",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "align": "flex-end",
                        "gap": "12px",
                        "btnList": [
                            {"id": "btn_p_submit", "text": "提交申报立项", "type": "primary", "action": "submit", "icon": "Check", "round": True},
                            {"id": "btn_p_draft", "text": "保存草稿", "type": "warning", "action": "custom", "icon": "Edit", "plain": True},
                            {"id": "btn_p_reset", "text": "重置填报", "type": "default", "action": "reset", "icon": "Refresh"}
                        ]
                    }
                }
            ]
        },
        {
            "id": "c_portal_cards_right",
            "nameDisplay": "数据洞察面板",
            "displayType": "cards",
            "span": 10,
            "w": 10,
            "props": {
                "header": "培训计划多维动态统计",
                "shadow": "hover"
            },
            "children": [
                {
                    "id": "c_p_chart_bar",
                    "nameDisplay": "部门申报统计",
                    "displayType": "barchart",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "title": "各主办部门申报项目分布",
                        "dataSourceMode": "service",
                        "serviceCode": "chart_dept_user_stat",
                        "serviceName": "部门人员分布统计服务",
                        "categoryField": "category",
                        "valueField": "total_count"
                    }
                },
                {
                    "id": "c_p_chart_divider",
                    "nameDisplay": "分割线",
                    "displayType": "divider",
                    "span": 24,
                    "w": 24
                },
                {
                    "id": "c_p_chart_pie",
                    "nameDisplay": "类别结构占比",
                    "displayType": "piechart",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "title": "年度培训项目类别分布",
                        "dataSourceMode": "service",
                        "serviceCode": "edu_plan_type_stat",
                        "serviceName": "年度培训计划类别分布统计",
                        "categoryField": "category",
                        "valueField": "total_count"
                    }
                },
                {
                    "id": "c_p_chart_line",
                    "nameDisplay": "状态分布趋势",
                    "displayType": "linechart",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "title": "培训计划审批状态分布",
                        "dataSourceMode": "service",
                        "serviceCode": "edu_plan_status_stat",
                        "serviceName": "年度培训计划状态统计",
                        "categoryField": "category",
                        "valueField": "total_count"
                    }
                }
            ]
        },
        {
            "id": "c_portal_collapse_guide",
            "nameDisplay": "申报政策指南",
            "displayType": "collapse",
            "span": 24,
            "w": 24,
            "props": {"title": "年度培训计划申报政策指南与规程制度"},
            "children": [
                {
                    "id": "c_p_rule_1",
                    "nameDisplay": "申报门槛",
                    "displayType": "remark",
                    "span": 24,
                    "defaultValue": "【申报须知】各业务部门根据集团年度战略发展重点组织立项，单项预算超过30万元的项目须附可行性论证报告。"
                },
                {
                    "id": "c_p_rule_2",
                    "nameDisplay": "经费规范",
                    "displayType": "remark",
                    "span": 24,
                    "defaultValue": "【预算支出规范】培训预算包含师资酬金、教材课件开发、场地租赁及考务认证费用，严禁超范围列支非培训用途支出。"
                }
            ]
        }
    ]
    return {
        "html": html,
        "form": {
            "formRef": "elForm",
            "formModel": "formData",
            "size": "default",
            "labelPosition": "right",
            "labelWidth": 120,
            "gutter": 15,
            "bgColor": "#ffffff",
            "borderRadius": 4
        }
    }

def build_academic_affairs_board_config():
    """3. 教务工作台页面配置"""
    html = [
        {
            "id": "c_affairs_alert_01",
            "nameDisplay": "教务调度通告",
            "displayType": "alert",
            "span": 24,
            "w": 24,
            "props": {
                "title": "【教务运行保障中心】本月累计开班 12 期，在训学员 450 余人，请各班主任提前完成排课核验、教学场地调度及学员结业评估归档。",
                "type": "success",
                "effect": "light",
                "closable": True,
                "showIcon": True
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_affairs_matrix_01",
            "nameDisplay": "当前运行班次",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "当前在训运行班次",
                "value": "12",
                "unit": "个",
                "color": "#1890ff",
                "bgColor": "#eff6ff",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_affairs_matrix_02",
            "nameDisplay": "在训学员规模",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "在籍学员总人数",
                "value": "456",
                "unit": "人",
                "color": "#059669",
                "bgColor": "#f0fdf4",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_affairs_matrix_03",
            "nameDisplay": "待排课班次",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "教务待排日程班次",
                "value": "3",
                "unit": "期",
                "color": "#d97706",
                "bgColor": "#fffbeb",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_affairs_matrix_04",
            "nameDisplay": "教学综合满意度",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "学员综合满意度",
                "value": "98.6",
                "unit": "%",
                "color": "#dc2626",
                "bgColor": "#fef2f2",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_affairs_divider_01",
            "nameDisplay": "分割线",
            "displayType": "divider",
            "span": 24,
            "w": 24,
            "props": {"title": "班次运营管理与教务排课协同"}
        },
        {
            "id": "c_affairs_tabs_main",
            "nameDisplay": "教务标签页",
            "displayType": "tabs",
            "span": 15,
            "w": 15,
            "activeTab": "tab_class_setup",
            "tabs": [
                {
                    "label": "培训班次快速设立与排期",
                    "name": "tab_class_setup",
                    "children": [
                        {
                            "id": "c_af_input_title",
                            "nameDisplay": "班级名称",
                            "displayType": "input",
                            "columnName": "title",
                            "span": 24,
                            "w": 24,
                            "placeholder": "请输入培训班名称，如：2026年第1期领航计划中层干部管理研修班",
                            "required": 1
                        },
                        {
                            "id": "c_af_input_no",
                            "nameDisplay": "班级编码",
                            "displayType": "input",
                            "columnName": "class_no",
                            "span": 12,
                            "w": 12,
                            "placeholder": "自动或手动输入班级编码，如：CLS-2026-001",
                            "required": 1
                        },
                        {
                            "id": "c_af_select_mode",
                            "nameDisplay": "培训形式",
                            "displayType": "select",
                            "columnName": "train_mode",
                            "span": 12,
                            "w": 12,
                            "defaultValue": "offline",
                            "optionsArray": [
                                {"label": "线下集中封闭面授", "value": "offline"},
                                {"label": "线上远程互动直播", "value": "online"},
                                {"label": "混合式实战训练营", "value": "mixed"},
                                {"label": "外部高端研修研讨", "value": "external"}
                            ],
                            "required": 1
                        },
                        {
                            "id": "c_af_date_start",
                            "nameDisplay": "开班日期",
                            "displayType": "date-picker",
                            "columnName": "start_date",
                            "span": 12,
                            "w": 12,
                            "required": 1
                        },
                        {
                            "id": "c_af_date_end",
                            "nameDisplay": "结班日期",
                            "displayType": "date-picker",
                            "columnName": "end_date",
                            "span": 12,
                            "w": 12,
                            "required": 1
                        },
                        {
                            "id": "c_af_relate_head_teacher",
                            "nameDisplay": "班主任",
                            "displayType": "relate-user",
                            "columnName": "head_teacher",
                            "span": 12,
                            "w": 12,
                            "placeholder": "请指派班主任老师",
                            "required": 1
                        },
                        {
                            "id": "c_af_num_quota",
                            "nameDisplay": "招生名额(人)",
                            "displayType": "input-number",
                            "columnName": "person_quota",
                            "span": 12,
                            "w": 12,
                            "defaultValue": 50
                        },
                        {
                            "id": "c_af_input_place",
                            "nameDisplay": "办班地点",
                            "displayType": "input",
                            "columnName": "class_place",
                            "span": 24,
                            "w": 24,
                            "placeholder": "请输入授课地点或线上会议室地址"
                        },
                        {
                            "id": "c_af_textarea_note",
                            "nameDisplay": "招生与开课说明",
                            "displayType": "textarea",
                            "columnName": "enroll_note",
                            "span": 24,
                            "w": 24,
                            "placeholder": "请说明招生对象要求、课前预习资料及考勤要求"
                        },
                        {
                            "id": "c_af_upload_attach",
                            "nameDisplay": "课程大纲与课表",
                            "displayType": "upload",
                            "columnName": "attachment",
                            "span": 24,
                            "w": 24
                        },
                        {
                            "id": "c_af_buttons_action",
                            "nameDisplay": "操作按钮组",
                            "displayType": "buttons",
                            "span": 24,
                            "w": 24,
                            "props": {
                                "align": "flex-end",
                                "gap": "12px",
                                "btnList": [
                                    {"id": "btn_af_submit", "text": "保存班级信息", "type": "primary", "action": "submit", "icon": "Check", "round": True},
                                    {"id": "btn_af_reset", "text": "重置输入", "type": "default", "action": "reset", "icon": "Refresh"}
                                ]
                            }
                        }
                    ]
                },
                {
                    "label": "教务规程与结业指南",
                    "name": "tab_affairs_rules",
                    "children": [
                        {
                            "id": "c_af_remark_guide",
                            "nameDisplay": "教务守则",
                            "displayType": "remark",
                            "span": 24,
                            "defaultValue": "【教务运行规章】1. 班主任负责全流程签到考勤与纪律督导；2. 缺勤达20%以上取消当期结业评优资格；3. 结课后3个工作日内完成学员考评成绩录入。"
                        },
                        {
                            "id": "c_af_collapse_details",
                            "nameDisplay": "教务标准折叠面板",
                            "displayType": "collapse",
                            "span": 24,
                            "w": 24,
                            "props": {"title": "培训班教学质量管理规范细则"},
                            "children": [
                                {
                                    "id": "c_af_rule_item_1",
                                    "nameDisplay": "学员管理",
                                    "displayType": "remark",
                                    "span": 24,
                                    "defaultValue": "第一条：严格执行请假报备制度，请假须经学员主管领导与班主任双重批准。"
                                },
                                {
                                    "id": "c_af_rule_item_2",
                                    "nameDisplay": "档案归档",
                                    "displayType": "remark",
                                    "span": 24,
                                    "defaultValue": "第二条：每期结课后需归档学员签到表、教学质量问卷、优秀学员名单及现场影像资料。"
                                }
                            ]
                        }
                    ]
                }
            ]
        },
        {
            "id": "c_affairs_cards_stats",
            "nameDisplay": "统计分析面板",
            "displayType": "cards",
            "span": 9,
            "w": 9,
            "props": {
                "header": "教务运行多维监控看板",
                "shadow": "hover"
            },
            "children": [
                {
                    "id": "c_af_chart_bar",
                    "nameDisplay": "各基地办班统计",
                    "displayType": "barchart",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "title": "各培训基地开班数量对比",
                        "dataSourceMode": "service",
                        "serviceCode": "chart_dept_user_stat",
                        "serviceName": "部门人员分布统计服务",
                        "categoryField": "category",
                        "valueField": "total_count"
                    }
                },
                {
                    "id": "c_af_chart_divider",
                    "nameDisplay": "图表分割线",
                    "displayType": "divider",
                    "span": 24,
                    "w": 24
                },
                {
                    "id": "c_af_chart_pie",
                    "nameDisplay": "在训专业结构",
                    "displayType": "piechart",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "title": "在训专业课程类型分布",
                        "dataSourceMode": "service",
                        "serviceCode": "edu_plan_type_stat",
                        "serviceName": "年度培训计划类别分布统计",
                        "categoryField": "category",
                        "valueField": "total_count"
                    }
                },
                {
                    "id": "c_af_chart_line",
                    "nameDisplay": "开班排期趋势",
                    "displayType": "linechart",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "title": "近6个月培训班次开设走势",
                        "dataSourceMode": "service",
                        "serviceCode": "edu_plan_status_stat",
                        "serviceName": "年度培训计划状态统计",
                        "categoryField": "category",
                        "valueField": "total_count"
                    }
                }
            ]
        }
    ]
    return {
        "html": html,
        "form": {
            "formRef": "elForm",
            "formModel": "formData",
            "size": "default",
            "labelPosition": "right",
            "labelWidth": 120,
            "gutter": 15,
            "bgColor": "#ffffff",
            "borderRadius": 4
        }
    }

def build_review_meeting_board_config():
    """4. 评审会议工作台页面配置"""
    html = [
        {
            "id": "c_review_alert_01",
            "nameDisplay": "评审通告",
            "displayType": "alert",
            "span": 24,
            "w": 24,
            "props": {
                "title": "【培训方案评审委员会工作台】本季度专家立项评审会已开启线上协同，请各评审专家根据培训大纲、师资水平及预算合理性进行合议并签署结论。",
                "type": "warning",
                "effect": "light",
                "closable": True,
                "showIcon": True
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_review_matrix_01",
            "nameDisplay": "待审方案数量",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "待评审项目方案数",
                "value": "9",
                "unit": "个",
                "color": "#d97706",
                "bgColor": "#fffbeb",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_review_matrix_02",
            "nameDisplay": "已召开评审会",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "本年度已召开评审会",
                "value": "15",
                "unit": "场",
                "color": "#2563eb",
                "bgColor": "#eff6ff",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_review_matrix_03",
            "nameDisplay": "专家平均打分",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "参评项目平均综合分",
                "value": "89.2",
                "unit": "分",
                "color": "#059669",
                "bgColor": "#f0fdf4",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_review_matrix_04",
            "nameDisplay": "方案评审通过率",
            "displayType": "matrix",
            "span": 6,
            "w": 6,
            "props": {
                "title": "方案终审通过率",
                "value": "86.7",
                "unit": "%",
                "color": "#7c3aed",
                "bgColor": "#faf5ff",
                "dataSourceMode": "static"
            },
            "showConfig": {"show": True, "condition": "and", "configs": []}
        },
        {
            "id": "c_review_divider_01",
            "nameDisplay": "分割线",
            "displayType": "divider",
            "span": 24,
            "w": 24,
            "props": {"title": "评审会议决议登记与专家意见会签"}
        },
        {
            "id": "c_review_tabs_main",
            "nameDisplay": "评审标签页",
            "displayType": "tabs",
            "span": 15,
            "w": 15,
            "activeTab": "tab_meeting_form",
            "tabs": [
                {
                    "label": "评审会议决议与纪要登记",
                    "name": "tab_meeting_form",
                    "children": [
                        {
                            "id": "c_rm_input_title",
                            "nameDisplay": "会议主题",
                            "displayType": "input",
                            "columnName": "title",
                            "span": 24,
                            "w": 24,
                            "placeholder": "请输入会议全称，如：2026年第二批关键岗位能力培训方案专家评审会",
                            "required": 1
                        },
                        {
                            "id": "c_rm_input_no",
                            "nameDisplay": "会议编号",
                            "displayType": "input",
                            "columnName": "meeting_no",
                            "span": 12,
                            "w": 12,
                            "placeholder": "例如：REV-2026-03-01",
                            "required": 1
                        },
                        {
                            "id": "c_rm_radio_mode",
                            "nameDisplay": "会议形式",
                            "displayType": "radio",
                            "columnName": "meeting_mode",
                            "span": 12,
                            "w": 12,
                            "defaultValue": "offline",
                            "optionsArray": [
                                {"label": "现场专家评审", "value": "offline"},
                                {"label": "远程视频会议", "value": "video"},
                                {"label": "线上书面会审", "value": "online"}
                            ],
                            "required": 1
                        },
                        {
                            "id": "c_rm_input_plan_name",
                            "nameDisplay": "评审方案名称",
                            "displayType": "input",
                            "columnName": "plan_name",
                            "span": 24,
                            "w": 24,
                            "placeholder": "请输入被评审的培训方案名称",
                            "required": 1
                        },
                        {
                            "id": "c_rm_relate_host",
                            "nameDisplay": "会议主持人",
                            "displayType": "relate-user",
                            "columnName": "host_user",
                            "span": 12,
                            "w": 12,
                            "placeholder": "选择会议主持人",
                            "required": 1
                        },
                        {
                            "id": "c_rm_date_meeting",
                            "nameDisplay": "会议日期",
                            "displayType": "date-picker",
                            "columnName": "meeting_date",
                            "span": 12,
                            "w": 12,
                            "required": 1
                        },
                        {
                            "id": "c_rm_input_place",
                            "nameDisplay": "会议地点",
                            "displayType": "input",
                            "columnName": "meeting_place",
                            "span": 12,
                            "w": 12,
                            "placeholder": "会议室或视频链接"
                        },
                        {
                            "id": "c_rm_num_score",
                            "nameDisplay": "专家综合均分",
                            "displayType": "input-number",
                            "columnName": "avg_score",
                            "span": 12,
                            "w": 12,
                            "defaultValue": 90.0
                        },
                        {
                            "id": "c_rm_select_result",
                            "nameDisplay": "最终评审结论",
                            "displayType": "select",
                            "columnName": "review_result",
                            "span": 24,
                            "w": 24,
                            "defaultValue": "pass",
                            "optionsArray": [
                                {"label": "同意立项实施", "value": "pass"},
                                {"label": "修改方案后复审", "value": "modify"},
                                {"label": "暂缓立项研究", "value": "pending"},
                                {"label": "不予立项批准", "value": "reject"}
                            ]
                        },
                        {
                            "id": "c_rm_textarea_minutes",
                            "nameDisplay": "会议纪要与专家意见",
                            "displayType": "textarea",
                            "columnName": "minutes_text",
                            "span": 24,
                            "w": 24,
                            "placeholder": "请综合录入参会专家对课程设置、教学师资及预算额度的合议意见"
                        },
                        {
                            "id": "c_rm_textarea_rectify",
                            "nameDisplay": "整改建议清单",
                            "displayType": "textarea",
                            "columnName": "rectify_list",
                            "span": 24,
                            "w": 24,
                            "placeholder": "若需修改方案，请逐项列出整改建议与交付时间节点"
                        },
                        {
                            "id": "c_rm_upload_attach",
                            "nameDisplay": "评审签字表及决议文件",
                            "displayType": "upload",
                            "columnName": "attachment",
                            "span": 24,
                            "w": 24
                        },
                        {
                            "id": "c_rm_buttons_action",
                            "nameDisplay": "操作按钮组",
                            "displayType": "buttons",
                            "span": 24,
                            "w": 24,
                            "props": {
                                "align": "flex-end",
                                "gap": "12px",
                                "btnList": [
                                    {"id": "btn_rm_submit", "text": "保存评审决议", "type": "primary", "action": "submit", "icon": "Check", "round": True},
                                    {"id": "btn_rm_reset", "text": "重置表单", "type": "default", "action": "reset", "icon": "Refresh"}
                                ]
                            }
                        }
                    ]
                },
                {
                    "label": "评审规范与评价指标",
                    "name": "tab_review_rules",
                    "children": [
                        {
                            "id": "c_rm_remark_guide",
                            "nameDisplay": "评审准则",
                            "displayType": "remark",
                            "span": 24,
                            "defaultValue": "【立项评审准则】1. 紧贴主业关键技能短板（权重30%）；2. 师资资质与实践案例匹配度（权重30%）；3. 费用预算测算合理公允性（权重25%）；4. 结业考核成果可验证性（权重15%）。"
                        },
                        {
                            "id": "c_rm_collapse_details",
                            "nameDisplay": "评分细则折叠面板",
                            "displayType": "collapse",
                            "span": 24,
                            "w": 24,
                            "props": {"title": "培训立项评审评分及一票否决项"},
                            "children": [
                                {
                                    "id": "c_rm_rule_1",
                                    "nameDisplay": "一票否决项",
                                    "displayType": "remark",
                                    "span": 24,
                                    "defaultValue": "涉密培训未采取保密防范措施、师资存在不良合规记录或预算列支无关商业消费的，一律予以一票否决。"
                                },
                                {
                                    "id": "c_rm_rule_2",
                                    "nameDisplay": "复议机制",
                                    "displayType": "remark",
                                    "span": 24,
                                    "defaultValue": "结论为“修改方案后复审”的项目，申报部门应在7个工作日内提交复核申请，逾期按自动放弃处理。"
                                }
                            ]
                        }
                    ]
                }
            ]
        },
        {
            "id": "c_review_cards_stats",
            "nameDisplay": "统计分析面板",
            "displayType": "cards",
            "span": 9,
            "w": 9,
            "props": {
                "header": "评审结果与时效动态分析",
                "shadow": "hover"
            },
            "children": [
                {
                    "id": "c_rm_chart_bar",
                    "nameDisplay": "方案审议情况",
                    "displayType": "barchart",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "title": "各类培训方案审议通过数量",
                        "dataSourceMode": "service",
                        "serviceCode": "chart_dept_user_stat",
                        "serviceName": "部门人员分布统计服务",
                        "categoryField": "category",
                        "valueField": "total_count"
                    }
                },
                {
                    "id": "c_rm_chart_divider",
                    "nameDisplay": "图表分割线",
                    "displayType": "divider",
                    "span": 24,
                    "w": 24
                },
                {
                    "id": "c_rm_chart_pie",
                    "nameDisplay": "结论占比",
                    "displayType": "piechart",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "title": "评审结论分布占比",
                        "dataSourceMode": "service",
                        "serviceCode": "edu_plan_type_stat",
                        "serviceName": "年度培训计划类别分布统计",
                        "categoryField": "category",
                        "valueField": "total_count"
                    }
                },
                {
                    "id": "c_rm_chart_line",
                    "nameDisplay": "各月度评审趋势",
                    "displayType": "linechart",
                    "span": 24,
                    "w": 24,
                    "props": {
                        "title": "各月度方案评审召开趋势",
                        "dataSourceMode": "service",
                        "serviceCode": "edu_plan_status_stat",
                        "serviceName": "年度培训计划状态统计",
                        "categoryField": "category",
                        "valueField": "total_count"
                    }
                }
            ]
        }
    ]
    return {
        "html": html,
        "form": {
            "formRef": "elForm",
            "formModel": "formData",
            "size": "default",
            "labelPosition": "right",
            "labelWidth": 120,
            "gutter": 15,
            "bgColor": "#ffffff",
            "borderRadius": 4
        }
    }

def main():
    token = get_token()
    headers = {'Authorization': f'Bearer {token}', 'Content-Type': 'application/json'}

    pages_to_generate = [
        {
            "id": "b0100000000040008000000000000001",
            "name": "年度培训计划门户页面",
            "pageName": "edu_annual_plan_portal.vue",
            "moduleId": "378130359344304128",
            "isPc": 1,
            "isTemplate": 0,
            "showType": 1,
            "config": build_annual_plan_portal_config()
        },
        {
            "id": "b0100000000040008000000000000003",
            "name": "教务工作台页面",
            "pageName": "edu_academic_affairs_board.vue",
            "moduleId": "378136999573458944",
            "isPc": 1,
            "isTemplate": 0,
            "showType": 1,
            "config": build_academic_affairs_board_config()
        },
        {
            "id": "b0100000000040008000000000000004",
            "name": "评审会议工作台页面",
            "pageName": "edu_review_meeting_board.vue",
            "moduleId": "378130360757784576",
            "isPc": 1,
            "isTemplate": 0,
            "showType": 1,
            "config": build_review_meeting_board_config()
        }
    ]

    print(">>> 步骤1: 在本地编译生成3条新的可视化设计测试用例...")
    for p in pages_to_generate:
        body = {
            "id": p["id"],
            "name": p["name"],
            "pageName": p["pageName"],
            "moduleId": p["moduleId"],
            "isPc": p["isPc"],
            "isTemplate": p["isTemplate"],
            "showType": p["showType"],
            "configs": json.dumps(p["config"], ensure_ascii=False)
        }
        res = requests.post('http://127.0.0.1:8080/api/visualization/template/generator', json=body, headers=headers)
        data = res.json()
        if data.get('code') == 200:
            print(f" [+] 成功生成页面: {p['name']} ({p['pageName']})")
        else:
            print(f" [-] 生成失败: {p['name']}, 错误: {data}")

    # 同时重新编译并同步一次已有的第4个页面：年度培训计划工作台
    print(">>> 重新编译同步已有页面: 年度培训计划工作台...")
    conn = pymysql.connect(**LOCAL_DB)
    cursor = conn.cursor(pymysql.cursors.DictCursor)
    cursor.execute("SELECT * FROM sys_visualization_template WHERE id = 'afc910f1adce4ef4b95abb08495d1cc3'")
    board_row = cursor.fetchone()
    if board_row:
        body = {
            "id": board_row["id"],
            "name": board_row["name"],
            "pageName": board_row["page_name"],
            "moduleId": board_row["module_id"],
            "isPc": board_row["is_pc"],
            "isTemplate": board_row["is_template"],
            "showType": board_row["show_type"],
            "configs": board_row["configs"]
        }
        res = requests.post('http://127.0.0.1:8080/api/visualization/template/generator', json=body, headers=headers)
        print(f" [+] 年度培训计划工作台编译同步结果: {res.json().get('code')} {res.json().get('msg')}")

    conn.close()

if __name__ == '__main__':
    main()
