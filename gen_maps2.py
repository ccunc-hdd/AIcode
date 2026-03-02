import json
import re

def to_java(obj, indent=2):
    ind = " " * (indent * 4)
    next_ind = " " * ((indent + 1) * 4)
    if isinstance(obj, dict):
        if len(obj) == 0:
            return "java.util.Map.of()"
        elif len(obj) <= 10:
            entries = []
            for k, v in obj.items():
                entries.append(f'{next_ind}"{k}", {to_java(v, indent + 1).lstrip()}')
            joined = ",\n".join(entries)
            return f"java.util.Map.of(\n{joined}\n{ind})"
        else:
            entries = []
            for k, v in obj.items():
                entries.append(f'{next_ind}java.util.Map.entry("{k}", {to_java(v, indent + 1).lstrip()})')
            joined = ",\n".join(entries)
            return f"java.util.Map.ofEntries(\n{joined}\n{ind})"
    elif isinstance(obj, list):
        if len(obj) == 0:
            return "java.util.List.of()"
        else:
            items = [f"{next_ind}{to_java(item, indent + 1).lstrip()}" for item in obj]
            joined = ",\n".join(items)
            return f"java.util.List.of(\n{joined}\n{ind})"
    elif isinstance(obj, str):
        escaped = obj.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n').replace('\r', '\\r')
        return f'"{escaped}"'
    elif isinstance(obj, bool):
        return "true" if obj else "false"
    elif obj is None:
        return "null"
    elif isinstance(obj, (int, float)):
        return str(obj)
    else:
        return f'"{str(obj)}"'

java_file = '/Volumes/XU/projects/base-ry/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/utils/AmisSchemaTemplates.java'
with open(java_file, 'r', encoding='utf-8') as f:
    content = f.read()

out_file = open('/Volumes/XU/projects/base-ry/java_maps_output.txt', 'w', encoding='utf-8')

names = ["ADD_FORM_SCHEMA", "EDIT_FORM_SCHEMA", "VIEW_FORM_SCHEMA", "LIST_PAGE_SCHEMA"]
for name in names:
    pattern = rf'public\s+static\s+final\s+String\s+{name}\s*=\s*(.*?);'
    match = re.search(pattern, content, re.DOTALL)
    if match:
        java_str = match.group(1).strip()
        print(f"Found {name}!")
        try:
            # Join all concatenated string literals
            clean_str = re.sub(r'"\s*\+\s*[\r\n]*\s*"', '', java_str)
            # Remove leading and trailing quote
            if clean_str.startswith('"'): clean_str = clean_str[1:]
            if clean_str.endswith('"'): clean_str = clean_str[:-1]

            clean_str = clean_str.replace('\\"', '"')
            clean_str = clean_str.replace('\\n', '\n')
            
            obj = json.loads(clean_str, strict=False)
            java_code = f"    public static final java.util.Map<String, Object> {name}_MAP =\n" + to_java(obj, 1) + ";\n"
            out_file.write(java_code)
            print(f"Successfully wrote {name}")
        except Exception as e:
            print(f"Error parsing {name}: {e}")
            out_file.write(f"// Error parsing {name}: {e}\n\n")
            out_file.write("/*" + clean_str + "*/")
    else:
        print(f"Did not find {name}")
out_file.close()
