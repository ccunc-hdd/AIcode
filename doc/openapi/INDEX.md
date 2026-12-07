# OpenAPI 接口索引

来源：`openapi.json`（paths=54，operations=69）

## 按路径前缀汇总

| 前缀 | 数量 |
|---|---:|
| `/system` | 38 |
| `/lowCode` | 12 |
| `/api` | 10 |
| `/captcha` | 2 |
| `/flow` | 2 |
| `/captchaImage` | 1 |
| `/common` | 1 |
| `/getInfo` | 1 |
| `/getRouters` | 1 |
| `/login` | 1 |

## 明细

| Method | Path | Summary |
|---|---|---|
| POST | `/api/lc/flow/submit` | submit_1 |
| POST | `/api/lc/model/column` | addModelColumn |
| PUT | `/api/lc/model/column` | editModelColumn |
| DELETE | `/api/lc/model/column/{id}` | removeModelColumn |
| GET | `/api/lc/model/column/{id}` | getModelColumn |
| POST | `/api/lc/model/table` | addModelTable |
| PUT | `/api/lc/model/table` | editModelTable |
| GET | `/api/lc/model/table/page` | getModelTablePage |
| DELETE | `/api/lc/model/table/{id}` | removeModelTable |
| GET | `/api/lc/model/table/{id}` | getModelTable |
| POST | `/captcha/check` | 校验滑块验证码 |
| POST | `/captcha/gen` | 生成滑块验证码 |
| GET | `/captchaImage` | getCode |
| POST | `/common/upload` | uploadFile |
| GET | `/flow/execute/donePage` | donePage |
| GET | `/flow/execute/toDoPage` | toDoPage |
| GET | `/getInfo` | getInfo_25 |
| GET | `/getRouters` | getRouters |
| POST | `/login` | login |
| POST | `/lowCode/data/{tableName}` | saveOrUpdate |
| PUT | `/lowCode/data/{tableName}` | saveOrUpdate_1 |
| POST | `/lowCode/data/{tableName}/batch` | addBatch |
| PUT | `/lowCode/data/{tableName}/batch` | editBatch |
| POST | `/lowCode/data/{tableName}/batchDelete` | removeBatch |
| GET | `/lowCode/data/{tableName}/getInfoByParams` | getInfoByParams |
| GET | `/lowCode/data/{tableName}/list` | list_32 |
| DELETE | `/lowCode/data/{tableName}/{ids}` | remove_27 |
| GET | `/lowCode/data/{tableName}/{id}` | getInfo |
| PUT | `/lowCode/data/{tableName}/{id}` | edit_21 |
| POST | `/lowCode/file/upload/{tableName}` | upload_2 |
| GET | `/lowCode/model/table/info/{tableName}` | getModelTableInfo |
| POST | `/system/dept` | add_9 |
| PUT | `/system/dept` | edit_9 |
| GET | `/system/dept/list` | list_9 |
| DELETE | `/system/dept/{id}` | remove_1 |
| GET | `/system/dept/{id}` | getInfo_11 |
| POST | `/system/file/upload` | upload |
| POST | `/system/menu` | add_5 |
| PUT | `/system/menu` | edit_5 |
| GET | `/system/menu/list` | list_5 |
| DELETE | `/system/menu/{id}` | remove |
| GET | `/system/menu/{id}` | getInfo_8 |
| GET | `/system/message/inbox` | inbox |
| GET | `/system/message/tasks` | listTasks |
| GET | `/system/message/{id}` | getInfo_7 |
| POST | `/system/notice` | add_4 |
| PUT | `/system/notice` | edit_4 |
| GET | `/system/notice/list` | list_4 |
| DELETE | `/system/notice/{ids}` | remove_9 |
| GET | `/system/notice/{id}` | getInfo_6 |
| POST | `/system/post` | add_3 |
| PUT | `/system/post` | edit_3 |
| GET | `/system/post/list` | list_3 |
| DELETE | `/system/post/{ids}` | remove_8 |
| GET | `/system/post/{id}` | getInfo_5 |
| POST | `/system/role` | add_2 |
| PUT | `/system/role` | edit_2 |
| PUT | `/system/role/changeStatus` | changeStatus_1 |
| GET | `/system/role/list` | list_2 |
| DELETE | `/system/role/{ids}` | remove_7 |
| GET | `/system/role/{id}` | getInfo_4 |
| POST | `/system/user` | add_1 |
| PUT | `/system/user` | edit_1 |
| GET | `/system/user/` | getInfo_3 |
| PUT | `/system/user/changeStatus` | changeStatus |
| GET | `/system/user/list` | list_1 |
| PUT | `/system/user/resetPwd` | resetPwd |
| DELETE | `/system/user/{ids}` | remove_6 |
| GET | `/system/user/{id}` | getInfo_2 |
