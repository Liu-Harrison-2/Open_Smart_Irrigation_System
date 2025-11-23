# strawberry-irrigation-system
🍓 基于Spring Boot + React的智能农业灌溉系统，集成IoT传感器监测、MQTT通信、TimescaleDB时序数据处理与自动化控制
## 安全与密钥管理

- 不要在仓库中提交任何真实的令牌（如 `Authorization: Bearer XXX`）或密钥。
- JWT 密钥通过环境变量 `JWT_SECRET` 提供，配置示例：
  - PowerShell: `setx JWT_SECRET "your-dev-secret"` 或当前会话 ` $env:JWT_SECRET = "your-dev-secret"`
  - Bash/zsh: `export JWT_SECRET="your-dev-secret"`
- 本地启动：`mvn spring-boot:run`（确保环境变量已设置）。
- 如果曾泄露令牌或密钥：
  - 立即更换 `JWT_SECRET`；
  - 撤销所有刷新令牌：`POST /api/auth/revoke-all`（管理员），并强制用户重新登录；
  - 若敏感数据已写入历史提交，使用 `git filter-repo` 或 BFG Repo-Cleaner 清理历史，再强制推送。

## 文档与测试中的令牌占位符

- 文档中的示例使用占位符：`Authorization: Bearer <access_token>`、`<tampered_token_example>`，避免使用看起来真实的高熵字符串。
- Postman/HTTP文件请使用环境变量或占位符，而非硬编码真实令牌。

## JWT_SECRET 配置与令牌生效指南

### 1. 环境变量设置
- Windows PowerShell（当前会话，仅本终端生效）：
  - ` $env:JWT_SECRET = "your-strong-dev-secret" `
  - 验证当前会话：` Write-Output "Process=$env:JWT_SECRET" `
- Windows PowerShell（用户级持久化，需开新终端或重启IDE）：
  - ` setx JWT_SECRET "your-strong-dev-secret" `
  - 验证用户级/系统级：
    - ` [System.Environment]::GetEnvironmentVariable("JWT_SECRET", "User") `
    - ` [System.Environment]::GetEnvironmentVariable("JWT_SECRET", "Machine") `
- Bash/zsh（当前会话）：
  - ` export JWT_SECRET="your-strong-dev-secret" `
- IntelliJ IDEA（推荐）：
  - 打开 `Run → Edit Configurations…`
  - 选择 Spring Boot 运行项（例如 `BackendApplication`），在 `Environment variables` 添加：
    - 名称：`JWT_SECRET`
    - 值：`your-strong-dev-secret`
  - 若使用 Maven 运行（命令：`spring-boot:run`），同样在该运行配置的 `Environment variables` 添加上述变量。

提示：`your-strong-dev-secret` 是占位符，请使用高熵随机字符串（HS512要求≥64字节）。当前实现直接使用字符串的字节长度（不做Base64解码），因此请确保设置的值至少为64个字节（例如：88字符的Base64字符串、128字符的HEX字符串或≥64字符的ASCII随机串）。切换密钥并重启后，旧令牌将失效。

#### 生成强密钥示例（Windows PowerShell）
- 生成64字节随机并输出为Base64（约88字符）：
  - ` $bytes = New-Object 'System.Byte[]' 64; [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes); [Convert]::ToBase64String($bytes) `
- 设置当前会话变量：
  - ` $env:JWT_SECRET = "<上一步输出的Base64字符串>" `
- 持久化到用户环境（需新开终端或重启IDE）：
  - ` setx JWT_SECRET "<上一步输出的Base64字符串>" `

注意：由于应用直接使用字符串的字节作为密钥，以上Base64字符串本身（ASCII字符）已满足长度要求；如果希望以“原始64字节”作为密钥，可在代码中增加Base64解码再传入签名函数。

### 2. 启动应用
- 在已设置好 `JWT_SECRET` 的终端或IDE中运行：
  - ` cd backend && mvn spring-boot:run `
- 或构建后运行：
  - ` mvn -q -DskipTests package `
  - ` java -jar .\target\backend-*.jar `（确保执行该命令的进程环境里有 `JWT_SECRET`）

### 3. 令牌生效与使用流程
- 登录获取令牌：`POST /api/auth/login` → 返回 `accessToken` 与 `refreshToken`。
- 访问受保护资源：在请求头加入 `Authorization: Bearer <access_token>`，例如 `GET /api/users`。
- 刷新令牌：`POST /api/auth/refresh`，请求体：`{"refreshToken":"<refresh_token>"}`。
- 登出撤销刷新令牌：`POST /api/auth/logout`，请求体带 `refreshToken`。
- 撤销所有令牌（管理员）：`POST /api/auth/revoke-all`（头部需携带 `Authorization: Bearer <access_token>`）。
- 更换 `JWT_SECRET` 并重启后：旧令牌全部失效，这是正常安全行为。

### 4. PowerShell 快速示例
- 登录并保存令牌：
  - ` Invoke-RestMethod -Uri http://localhost:8080/api/auth/login -Method Post -ContentType 'application/json' -Body '{"username":"admin001","password":"admin123456"}' | % { $script:access=$_.data.accessToken; $script:refresh=$_.data.refreshToken } `
- 使用访问令牌访问受保护接口：
  - ` Invoke-RestMethod -Uri http://localhost:8080/api/users -Headers @{ Authorization = "Bearer $access" } `
- 刷新令牌：
  - ` Invoke-RestMethod -Uri http://localhost:8080/api/auth/refresh -Method Post -ContentType 'application/json' -Body (ConvertTo-Json @{ refreshToken = $refresh }) `
- 撤销所有令牌（管理员）：
  - ` Invoke-RestMethod -Uri http://localhost:8080/api/auth/revoke-all -Method Post -Headers @{ Authorization = "Bearer $access" } `

### 5. 常见问题与排查
- 设置后仍返回 401：确认 `JWT_SECRET` 在同一进程环境中已设置；检查请求头 `Authorization` 是否正确（无多余空格或引号）。
- 403 无权限：核对用户角色（管理员需具备 `ROLE_ADMIN`；普通用户访问管理员接口会返回 403）。
- `setx` 未生效：需开新终端或重启 IDE；建议在运行配置里直接设置环境变量。
- 文档与脚本：请使用占位符 `<access_token>`/`<refresh_token>`，不要硬编码真实令牌。
