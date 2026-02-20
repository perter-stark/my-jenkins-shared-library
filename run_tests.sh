#!/bin/bash
# run_tests.sh

cd /Users/guanguan/go/src/my-jenkins-shared-library

echo "=== 清理旧文件 ==="
rm -rf classes test-classes

echo "=== 创建目录 ==="
mkdir -p classes test-classes

echo "=== 编译源文件 ==="
find src -name "*.groovy" | xargs groovyc -d classes

if [ $? -ne 0 ]; then
    echo "源文件编译失败"
    exit 1
fi

echo "=== 源文件编译成功 ==="
echo "编译的类："
find classes -name "*.class"

echo "=== 编译测试文件 ==="
groovyc -cp classes -d test-classes test/groovy/*.groovy

if [ $? -ne 0 ]; then
    echo "测试文件编译失败"
    exit 1
fi

echo "=== 运行测试 ==="
echo "-------------------"
groovy -cp "classes:test-classes" test/groovy/StepValidatorTest.groovy