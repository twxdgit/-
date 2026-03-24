import json
import os

file_path = 'src/main/resources/data/attractions.json'
backup_path = file_path + '.bak'

# 备份原始文件
os.rename(file_path, backup_path)

with open(backup_path, 'r', encoding='utf-8') as f:
    data = json.load(f)

# 修正 ratingData
for attraction in data.get('attractions', []):
    if 'ratingData' in attraction and attraction['ratingData'] == [0]:
        attraction['ratingData'] = []

# 写回修复后的文件
with open(file_path, 'w', encoding='utf-8') as f:
    json.dump(data, f, indent=4, ensure_ascii=False)

print(f"JSON文件 '{file_path}' 已被修复和格式化。")
