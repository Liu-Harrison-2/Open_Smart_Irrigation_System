#!/bin/bash
# Git历史敏感信息手动清理脚本

echo "🚀 开始手动清理Git历史中的敏感信息..."

# 备份当前状态
echo "📦 创建备份..."
git tag backup-before-cleanup-manual

# 创建临时工作目录
TEMP_DIR=$(mktemp -d)
echo "📁 工作目录: $TEMP_DIR"

# 导出所有提交
echo "📤 导出所有提交..."
git fast-export --all > "$TEMP_DIR/full-export"

# 处理导出的数据
echo "🔧 处理敏感信息..."
cat "$TEMP_DIR/full-export" | \
    sed 's/jdbc:postgresql:\/\/[^\/]*\//jdbc:postgresql:\/\/localhost\//g' | \
    sed 's/username: [^\n]*/username: \${DB_USERNAME:}/g' | \
    sed 's/password: [^\n]*/password: \${DB_PASSWORD:}/g' | \
    sed 's/secret: [^\n]*/secret: \${JWT_SECRET:}/g' > "$TEMP_DIR/cleaned-export"

# 导入清理后的数据
echo "📥 导入清理后的数据..."
git checkout --orphan cleaned-history
rm -rf *
git fast-import < "$TEMP_DIR/cleaned-export"

# 清理临时文件
rm -rf "$TEMP_DIR"

echo "✅ 手动清理完成！"
echo ""
echo "📋 下一步操作："
echo "1. 检查清理结果: git log --oneline -10"
echo "2. 强制推送到远程仓库: git push origin --force --all"
echo "3. 强制推送标签: git push origin --force --tags"
echo "4. 通知所有协作者重新克隆仓库"