## 六、数据服务接口命名规范

服务编码（`code`）为页面 API 路径的唯一标识，命名规则：**`<业务模块编码>_<功能语义>_<动作后缀>`**，全小写蛇形命名。

| 动作后缀 | 类型 | 语义 | 项目示例 |
| :--- | :--- | :--- | :--- |
| `_list` / `_list_year` | 查询类 | 列表查询（含按年份筛选） | `api_lc_jcxxtbjd_list_report`、`jcxxtbjd_list_year` |
| `_query` | 查询类 | 关联关系/选项查询 | `bxjgndgzjhbsgzt_zycgjh_relate_query` |
| `_exist` | 查询类 | 存在性校验 | `ndysqkbsgzt_cgzbqk_relate_exist` |
| `_relate` | 数据处理类 | 建立主表-子表关联 | `ndysqkbsgzt_cgzbqk_relate` |
| `_update` / `_save` / `_delete` | 数据处理类 | 更新/保存/删除 | — |

> 命名时优先复用页面模型表名作为前缀，保证同类页面接口编码可读、可检索。如列表页用 `{表}_list`、工作台主信息用 `{表}_workbench_info`。

---
