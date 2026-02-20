// debug.groovy - 用于调试共享库的入口脚本
import org.devops.StepExecutor
import org.devops.StepContext
import org.devops.StepValidator
import org.devops.PipelineBuilder

// 模拟 Jenkins 环境
class MockScript {
    def env = [BRANCH_NAME: 'main', BUILD_NUMBER: '123']
    def steps = []
    
    def echo(msg) { println "[echo] $msg" }
    def sh(cmd) { println "[sh] $cmd" }
    def error(msg) { throw new Exception(msg) }
    def checkout(config) { println "[checkout] $config" }
    def tool(config) { println "[tool] $config" }
}

// 模拟用户步骤
def steps = [
    [
        name: '代码检出',
        type: 'git',
        params: [branch: 'main']
    ],
    [
        name: '构建',
        type: 'gradle',  // 或 maven
        params: [tasks: 'build', jdk: '11']
    ]
]

// 执行调试
def script = new MockScript()
def context = new StepContext()
def executor = new StepExecutor()
def validator = new StepValidator()
def builder = new PipelineBuilder(validator, executor, context)

println "===== 开始调试共享库 ====="
builder.build(steps, script)
println "===== 调试完成 ====="