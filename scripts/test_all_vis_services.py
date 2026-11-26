import requests

codes = [
    'chart_dept_user_stat',
    'chart_radar_eval_stat',
    'chart_scatter_sample_stat',
    'flow_audit_progress',
    'flow_task_todo_list',
    'flow_rule_check_stat',
    'flow_space_resource_grid',
    'flow_time_schedule_list',
    'graph_org_tree_dept',
    'graph_data_lineage_trace',
    'graph_relation_network',
    'graph_sankey_flow',
    'graph_fishbone_causes',
    'graph_radial_tree_asset',
    'graph_cluster_equity',
    'graph_pipeline_steps',
    'graph_flyline_routes',
    'graph_space_heatmap',
    'graph_pivot_sales',
    'staff_geo_list'
]

passed = 0
failed = 0
print("=== 开始对可视化组件数据服务接口进行全面自动化测试 ===")

for c in codes:
    try:
        res = requests.post(f'http://127.0.0.1:8080/api/lc/data-service/{c}', json={}, timeout=5)
        data = res.json()
        if data.get('code') == 200:
            passed += 1
            payload = data.get('data')
            item_count = len(payload) if isinstance(payload, list) else (len(payload) if isinstance(payload, dict) else 1)
            print(f" [PASS] {c:<28} -> code=200, 数据规模: {item_count}")
        else:
            failed += 1
            print(f" [FAIL] {c:<28} -> code={data.get('code')}, msg={data.get('msg')}")
    except Exception as e:
        failed += 1
        print(f" [ERROR] {c:<28} -> {e}")

print(f"\n=== 测试汇总: 成功 {passed}/{len(codes)}, 失败 {failed} ===")
