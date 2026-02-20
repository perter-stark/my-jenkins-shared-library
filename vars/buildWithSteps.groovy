// vars/buildWithSteps.groovy
import org.devops.StepExecutor
import org.devops.StepValidator
import org.devops.PipelineBuilder
import org.devops.StepContext

def call(Map config = [:]) {
    // 验证必要参数
    if (!config.steps) {
        error "错误：必须提供 steps 参数"
    }
    
    if (!(config.steps instanceof List)) {
        error "错误：steps 必须是列表类型"
    }
    
    // 初始化全局上下文
    def context = new StepContext(config.context ?: [:])
    context.set('pipelineStartTime', new Date().format('yyyy-MM-dd HH:mm:ss'))
    context.set('workspace', config.workspace ?: env.WORKSPACE)
    
    // 初始化组件
    def validator = new StepValidator()
    def executor = new StepExecutor()
    def builder = new PipelineBuilder(validator, executor, context)
    
    // 构建并执行流水线
    builder.build(config.steps, this)
}
