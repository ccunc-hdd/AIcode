import pymysql
import json
import requests

LOCAL_DB = {
    'host': '127.0.0.1',
    'port': 3306,
    'user': 'root',
    'password': 'root',
    'database': 'base-ry',
    'charset': 'utf8mb4'
}

def setup_db():
    conn = pymysql.connect(**LOCAL_DB)
    with conn.cursor() as cur:
        # 1. 检查物理表现有字段
        cur.execute("DESC lc_test")
        cols = [r[0] for r in cur.fetchall()]
        print("Existing cols in lc_test:", cols)
        
        add_sqls = []
        if 'star_level' not in cols:
            add_sqls.append("ADD COLUMN `star_level` INT DEFAULT 5 COMMENT '综合评星'")
        if 'score' not in cols:
            add_sqls.append("ADD COLUMN `score` DECIMAL(10,2) DEFAULT 95.00 COMMENT '数值评分'")
        if 'category' not in cols:
            add_sqls.append("ADD COLUMN `category` VARCHAR(64) DEFAULT '五星标杆' COMMENT '评审类别'")
        if 'priority' not in cols:
            add_sqls.append("ADD COLUMN `priority` VARCHAR(32) DEFAULT '1' COMMENT '重要级别'")
        if 'is_active' not in cols:
            add_sqls.append("ADD COLUMN `is_active` CHAR(1) DEFAULT '1' COMMENT '启用状态'")
        if 'progress' not in cols:
            add_sqls.append("ADD COLUMN `progress` INT DEFAULT 80 COMMENT '完成进度'")
        if 'theme_color' not in cols:
            add_sqls.append("ADD COLUMN `theme_color` VARCHAR(32) DEFAULT '#409EFF' COMMENT '主题颜色'")
        if 'record_date' not in cols:
            add_sqls.append("ADD COLUMN `record_date` DATE COMMENT '登记日期'")

        if add_sqls:
            alter_sql = "ALTER TABLE lc_test " + ", ".join(add_sqls)
            print("Running ALTER SQL:", alter_sql)
            cur.execute(alter_sql)
            conn.commit()
            print("ALTER TABLE lc_test successfully!")
        else:
            print("All required columns already exist.")

        # 2. 检查 sys_lc_model_column 元数据
        table_id = 300865563570343936  # lc_test 的 table_id
        cur.execute("SELECT column_name FROM sys_lc_model_column WHERE table_id = %s", (table_id,))
        meta_cols = [r[0] for r in cur.fetchall()]
        print("Existing meta columns for lc_test:", len(meta_cols))

        fields_meta = [
            ('star_level', '综合评星', 'INT', 'rate', 5),
            ('score', '数值评分', 'DECIMAL', 'input-number', 6),
            ('category', '评审类别', 'VARCHAR', 'select', 7),
            ('priority', '重要级别', 'VARCHAR', 'radio', 8),
            ('is_active', '启用状态', 'CHAR', 'switch', 9),
            ('progress', '完成进度', 'INT', 'slider', 10),
            ('theme_color', '主题颜色', 'VARCHAR', 'color-picker', 11),
            ('record_date', '登记日期', 'DATE', 'date-picker', 12)
        ]

        for col_name, col_comment, col_type, display_type, sort_num in fields_meta:
            if col_name not in meta_cols:
                insert_meta_sql = """
                INSERT INTO sys_lc_model_column 
                (id, table_id, column_name, column_comment, column_type, component_type, is_required, is_list, is_insert, is_edit, is_query, sort_order, del_flag, create_time)
                VALUES 
                (FLOOR(100000000000000000 + RAND() * 899999999999999999), %s, %s, %s, %s, %s, 0, 1, 1, 1, 1, %s, '0', NOW())
                """
                cur.execute(insert_meta_sql, (table_id, col_name, col_comment, col_type, display_type, sort_num))
                print(f"Inserted metadata for {col_name}")
        conn.commit()

    conn.close()

if __name__ == '__main__':
    setup_db()
