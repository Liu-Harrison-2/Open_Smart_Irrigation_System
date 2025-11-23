#!/usr/bin/env python3
"""
Git历史敏感信息清理脚本
用于移除Git历史中的敏感配置信息
"""

import os
import subprocess
import tempfile
import shutil

def run_command(cmd, cwd=None):
    """运行shell命令"""
    try:
        result = subprocess.run(cmd, shell=True, capture_output=True, text=True, cwd=cwd)
        return result.returncode == 0, result.stdout, result.stderr
    except Exception as e:
        return False, "", str(e)

def create_replacement_rules():
    """创建替换规则文件"""
    rules = """
# 替换数据库连接信息
regex:jdbc:postgresql://[^/]+/ ==> jdbc:postgresql://localhost/

# 替换硬编码的用户名密码
regex:username: [^\\n]+ ==> username: ${DB_USERNAME:}
regex:password: [^\\n]+ ==> password: ${DB_PASSWORD:}

# 替换JWT密钥
regex:secret: [^\\n]+ ==> secret: ${JWT_SECRET:}

# 替换其他可能的敏感信息
regex:url: [^\\n]+ ==> url: ${DB_URL:}
    """
    
    with tempfile.NamedTemporaryFile(mode='w', delete=False, suffix='.txt') as f:
        f.write(rules)
        return f.name

def main():
    print("🚀 开始清理Git历史中的敏感信息...")
    
    # 检查当前目录是否为Git仓库
    success, stdout, stderr = run_command("git rev-parse --is-inside-work-tree")
    if not success:
        print("❌ 当前目录不是Git工作目录")
        return False
    
    # 创建备份标签
    print("📦 创建备份标签...")
    run_command("git tag backup-before-cleanup")
    
    # 创建替换规则文件
    print("📝 创建替换规则...")
    rules_file = create_replacement_rules()
    
    try:
        # 使用git filter-repo进行清理
        print("🧹 使用git-filter-repo清理历史...")
        cmd = f"git filter-repo --replace-text {rules_file} --force"
        success, stdout, stderr = run_command(cmd)
        
        if success:
            print("✅ 清理完成！")
            print("\n📋 下一步操作：")
            print("1. 检查清理结果: git log --oneline -10")
            print("2. 强制推送到远程仓库: git push origin --force --all")
            print("3. 强制推送标签: git push origin --force --tags")
            print("4. 通知所有协作者重新克隆仓库")
            return True
        else:
            print(f"❌ 清理失败: {stderr}")
            return False
            
    finally:
        # 清理临时文件
        os.unlink(rules_file)

if __name__ == "__main__":
    main()