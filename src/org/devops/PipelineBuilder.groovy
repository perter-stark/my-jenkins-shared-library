// src/org/devops/PipelineBuilder.groovy
package org.devops

class PipelineBuilder {
    
    private StepValidator validator
    private StepExecutor executor
    private StepContext context
    
    PipelineBuilder(StepValidator validator, StepExecutor executor, StepContext context) {
        this.validator = validator
        this.executor = executor
        this.context = context
    }
    
    // 构建并执行流水线
    void build(List steps, script) {
        // 验证所有步骤
        def validationResults = validator.validateAll(steps, context)
        
        // 检查验证结果
        def invalidSteps = validationResults.findAll { !it.valid }
        if (invalidSteps) {
            script.echo "===== 步骤验证失败 ====="
            invalidSteps.each { script.echo it.toString() }
            script.error "存在无效的步骤配置，流水线终止"
        }
        
        // 显示验证通过的步骤
        script.echo "===== 步骤验证通过 ====="
        validationResults.each { script.echo it.toString() }
        
        // 初始化流水线状态
        context.set('totalSteps', steps.size())
        context.set('completedSteps', 0)
        context.set('failedSteps', 0)
        
        // 设置超时控制
        if (context.get('timeout')) {
            script.timeout(time: context.get('timeout'), unit: 'MINUTES') {
                executeSteps(steps, script)
            }
        } else {
            executeSteps(steps, script)
        }
        
        // 生成执行报告
        generateReport(script)
    }
    
    private void executeSteps(List steps, script) {
        def results = []
        
        steps.eachWithIndex { step, index ->
            script.echo "\n===== 执行步骤 ${index + 1}/${context.get('totalSteps')}: ${step.name} ====="
            
            // 执行步骤
            def result = executor.execute(step, context, script)
            results << result
            
            // 更新计数
            if (!result.skipped) {
                context.set('completedSteps', context.get('completedSteps') + 1)
                if (!result.success) {
                    context.set('failedSteps', context.get('failedSteps') + 1)
                }
            }
            
            // 记录步骤结果
            context.shareData("step_${index}_result", result)
            
            // 检查是否应该继续
            if (!result.success && !step.ignoreFailure) {
                script.error "流水线终止于步骤: ${step.name}"
            }
        }
        
        // 保存所有结果
        context.shareData('execution_results', results)
    }
    
    private void generateReport(script) {
        script.echo "\n" + "=" * 60
        script.echo "📊 流水线执行报告"
        script.echo "=" * 60
        script.echo "开始时间: ${context.get('pipelineStartTime')}"
        script.echo "总步骤数: ${context.get('totalSteps')}"
        script.echo "完成步骤: ${context.get('completedSteps')}"
        script.echo "失败步骤: ${context.get('failedSteps')}"
        
        // 输出详细结果
        def results = context.getSharedData('execution_results')
        if (results) {
            script.echo "\n📋 步骤详情:"
            results.eachWithIndex { result, index ->
                script.echo "  ${index + 1}. ${result}"
            }
        }
        
        // 输出构建产物
        def artifacts = context.getArtifacts()
        if (artifacts) {
            script.echo "\n📦 构建产物:"
            artifacts.each { name, path ->
                script.echo "  - ${name}: ${path}"
            }
        }
        
        script.echo "=" * 60
    }
}