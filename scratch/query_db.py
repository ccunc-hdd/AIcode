import pymysql
import datetime
import json

def json_serial(obj):
    if isinstance(obj, (datetime.datetime, datetime.date)):
        return obj.isoformat()
    raise TypeError ("Type %s not serializable" % type(obj))

connection = pymysql.connect(
    host='localhost',
    user='root',
    password='root',
    database='base-ry',
    cursorclass=pymysql.cursors.DictCursor
)

try:
    with connection.cursor() as cursor:
        cursor.execute("SELECT * FROM dh_template LIMIT 10")
        rows = cursor.fetchall()
        print("\n=== dh_template rows ===")
        for r in rows:
            print(json.dumps(r, indent=2, ensure_ascii=False, default=json_serial))
finally:
    connection.close()
