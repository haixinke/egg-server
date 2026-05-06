#!/bin/bash

# Docker Desktop 手动下载安装脚本

echo "🚀 开始下载和安装 Docker Desktop..."

# 检测系统架构
ARCH=$(uname -m)
if [ "$ARCH" = "arm64" ]; then
    echo "✅ 检测到 Apple Silicon 芯片"
    DOCKER_URL="https://desktop.docker.com/mac/main/arm64/Docker.dmg"
else
    echo "✅ 检测到 Intel 芯片"
    DOCKER_URL="https://desktop.docker.com/mac/main/amd64/Docker.dmg"
fi

# 下载目录
DOWNLOAD_DIR="$HOME/Downloads"
DOCKER_DMG="$DOWNLOAD_DIR/Docker.dmg"

echo "📥 正在下载 Docker Desktop..."
echo "下载地址: $DOCKER_URL"

# 使用curl下载（支持断点续传）
curl -L "$DOCKER_URL" -o "$DOCKER_DMG" --progress-bar

if [ $? -eq 0 ]; then
    echo "✅ 下载完成！"

    # 挂载DMG文件
    echo "🔨 正在安装 Docker Desktop..."
    hdiutil attach "$DOCKER_DMG" -nobrowse -readonly

    # 复制应用
    cp -R /Volumes/Docker/Docker.app /Applications/

    # 卸载DMG
    hdiutil detach /Volumes/Docker

    echo "✅ Docker Desktop 安装完成！"
    echo ""
    echo "🚀 下一步操作："
    echo "1. 在启动台或应用程序文件夹中找到 Docker"
    echo "2. 双击启动 Docker Desktop"
    echo "3. 首次启动需要接受许可协议"
    echo "4. 启动后记得配置镜像加速源（见文档）"
    echo ""
    echo "启动命令："
    echo "   open -a Docker"
    echo ""
else
    echo "❌ 下载失败，请检查网络连接"
    echo "你也可以手动下载："
    echo "1. 访问：https://www.docker.com/products/docker-desktop/"
    echo "2. 选择 macOS 版本下载"
    exit 1
fi
