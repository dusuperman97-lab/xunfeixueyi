-- ============================================================
-- 头像 URL 存量数据清洗脚本
-- 目的：把历史入库的绝对 URL（含 localhost / 127.0.0.1 / 公网 IP）
--       剥成相对路径 /file/xxx.jpg，与前端 host / 端口 / 协议解耦。
-- 配套：后端 FileServiceImpl.upload 已返回 path 字段，
--       前端 MyUpload 入库改用相对路径，展示由 resolveFileUrl 拼前缀。
-- 执行时机：部署新版本前/后执行一次即可（重复执行幂等）。
-- ============================================================

-- 1) 学生表：只处理指向 /file/ 的历史绝对路径
UPDATE student
SET avatar_url = CONCAT('/file/', SUBSTRING_INDEX(avatar_url, '/', -1))
WHERE avatar_url LIKE 'http://localhost:9000/file/%'
   OR avatar_url LIKE 'http://127.0.0.1:9000/file/%'
   OR avatar_url LIKE 'http://47.97.153.1:9000/file/%';

-- 2) 管理员表：同上（若管理员头像也存在绝对路径）
UPDATE admin
SET avatar_url = CONCAT('/file/', SUBSTRING_INDEX(avatar_url, '/', -1))
WHERE avatar_url LIKE 'http://localhost:9000/file/%'
   OR avatar_url LIKE 'http://127.0.0.1:9000/file/%'
   OR avatar_url LIKE 'http://47.97.153.1:9000/file/%';

-- 3) 校验：应返回 0 行（若仍有结果，说明存在上述之外的 host 前缀，需补充规则）
SELECT id, username, avatar_url FROM student
WHERE avatar_url LIKE 'http%://%/file/%';
SELECT id, username, avatar_url FROM admin
WHERE avatar_url LIKE 'http%://%/file/%';
