#!/bin/sh

# Gradle wrapper 启动脚本（gradlew 的 sh 版本）
# 首次运行会下载 gradle 发布包，之后缓存复用。

set -e

BASE_DIR="$(cd "$(dirname "$0")" && pwd)"
PROP="$BASE_DIR/gradle/wrapper/gradle-wrapper.properties"

# 从 properties 读 distributionUrl
DIST_URL=$(grep -E '^distributionUrl=' "$PROP" | sed 's/^distributionUrl=//' | tr -d '\r')
DIST_URL=$(echo "$DIST_URL" | sed 's/\\:/:/g')

ZIP_NAME=$(basename "$DIST_URL")
GRADLE_VERSION_DIR="$HOME/.gradle/wrapper/dists/gradle-$(echo "$ZIP_NAME" | sed 's/-bin.zip//')"

# 简化处理：直接下载并解压到固定目录
DIST_DIR="$HOME/.gradle/wrapper/dists/enghelper-dist"
if [ ! -x "$DIST_DIR/bin/gradle" ]; then
  echo ">> 下载 gradle: $DIST_URL"
  mkdir -p "$DIST_DIR"
  curl -fsSL "$DIST_URL" -o /tmp/gradle.zip
  unzip -q -o /tmp/gradle.zip -d "$DIST_DIR"
  mv "$DIST_DIR"/gradle-*/* "$DIST_DIR"/ 2>/dev/null || true
fi

exec "$DIST_DIR/bin/gradle" "$@"
