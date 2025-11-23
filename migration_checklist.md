# 🚀 项目迁移安全检查清单

## ✅ 已完成步骤
- [ ] 创建新的干净项目目录
- [ ] 复制所有源代码文件
- [ ] 排除 .git 目录和历史文件
- [ ] 检查并清理配置文件

## 🔍 需要手动检查的文件

### 配置文件检查
- [ ] `src/main/resources/application.yml`
- [ ] `src/test/resources/application.yml`
- [ ] `src/test/resources/application-testcontainers.yml`
- [ ] 其他 .properties 或 .conf 文件

### 敏感信息验证
确保以下信息**不存在**于任何文件中：
- 真实数据库IP地址和端口
- 真实的用户名和密码
- 真实的API密钥和令牌
- 真实的JWT密钥
- 其他敏感配置

### 环境变量替换验证
确保以下格式正确：
```yaml
# ✅ 正确格式
url: ${DB_URL:}
username: ${DB_USERNAME:}
password: ${DB_PASSWORD:}
secret: ${JWT_SECRET:}
```

## 🛡️ 安全设置

### Git配置
- [ ] 初始化新的Git仓库：`git init`
- [ ] 设置正确的.gitignore文件
- [ ] 配置pre-commit钩子（可选）

### 环境配置
- [ ] 创建 `.env.example` 模板文件
- [ ] 更新README中的环境设置说明
- [ ] 验证所有环境变量都能正常工作

## 📤 仓库迁移

### GitHub操作
- [ ] 在GitHub创建新仓库
- [ ] 推送代码到新仓库
- [ ] 设置仓库为public/private
- [ ] 配置分支保护规则

### 协作者通知
- [ ] 通知所有协作者新仓库地址
- [ ] 提供新的克隆指令
- [ ] 更新所有文档中的仓库链接

## 🧪 最终验证

### 功能测试
- [ ] 项目能够正常编译
- [ ] 所有测试通过
- [ ] 应用能够正常启动
- [ ] 环境变量配置正确工作

### 安全扫描
- [ ] 使用 `git log` 验证历史干净
- [ ] 扫描代码确保无敏感信息泄露
- [ ] 验证.gitignore配置正确

---

## ⚠️ 重要提醒

1. **不要**从旧仓库直接复制.git目录
2. **不要**使用 `git clone` 然后删除.git的方式
3. **务必**手动检查每个配置文件
4. **建议**轮换所有曾经暴露的密钥和密码
5. **推荐**设置GitHub的secret scanning功能

## 🔗 有用的命令

```bash
# 初始化新仓库
git init
git add .
git commit -m "初始提交：干净版本，无敏感信息"

# 连接到新GitHub仓库
git remote add origin https://github.com/your-username/new-repo-name.git
git push -u origin main

# 检查历史是否干净
git log --oneline -20
git grep -n "password\|secret\|localhost" -- "*.yml" "*.yaml" "*.properties"
```