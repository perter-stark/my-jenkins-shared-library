#!/bin/bash

# 清理并重新编译
gradle clean
gradle build

# 查看依赖是否下载成功
gradle dependencies --configuration compileClasspath

# 在终端中运行以下命令，它可以显示更详细的警告信息，明确指出是哪部分配置导致了失败。
# ./gradlew build --warning-mode all