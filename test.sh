#!/bin/bash

# 1. 清理之前的编译
rm -rf classes test-classes

# 2. 创建输出目录
mkdir -p classes test-classes

# 3. 编译所有源文件
echo "编译源文件..."
groovyc -d classes src/org/devops/*.groovy

# 4. 验证编译是否成功
if [ $? -eq 0 ]; then
    echo "✓ 源文件编译成功"
    
    # 5. 查看编译后的类
    echo -e "\n编译后的类："
    ls -la classes/org/devops/
    
    # 6. 编译测试文件（包含源文件的classpath）
    echo -e "\n编译测试文件..."
    groovyc -cp classes -d test-classes test/groovy/StepValidatorTest.groovy
    
    # 7. 运行测试（包含所有classpath）
    echo -e "\n运行测试..."
    groovy -cp "classes:test-classes" test/groovy/StepValidatorTest.groovy
else
    echo "✗ 源文件编译失败"
fi