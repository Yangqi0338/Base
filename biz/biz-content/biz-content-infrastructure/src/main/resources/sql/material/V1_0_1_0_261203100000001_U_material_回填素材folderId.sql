-- Step 2: 回填普通素材（biz_type IS NULL）的 folder_id

UPDATE material m
JOIN folder f ON f.account_id = m.account_id AND f.type = 1 AND f.is_default = 1 AND f.del_flag = 0
SET m.folder_id = f.id
WHERE m.del_flag = 0 AND m.biz_type IS NULL AND m.folder_id IS NULL;
