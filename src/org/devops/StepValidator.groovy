// src/org/devops/StepValidator.groovy
package org.devops

class StepValidator {
    
    // 支持的步骤类型及必需参数
    private static final Map<String, List<String>> STEP_REQUIREMENTS = [
        'git': ['branch'],
        'maven': ['goals'],
        'gradle': ['tasks'],
        'sonar': ['projectKey'],
        'docker': ['dockerfile'],
        'kubernetes': ['manifest'],
        'shell': [],  // command 或 script 二选一
        'http': ['url'],
        'parallel': ['steps'],  // 并行步骤需要子步骤
        'stage': ['steps'],      // 串行阶段需要子步骤
        'nodejs': ['script'],
        'python': ['script']
    ]
    
    // 验证单个步骤
    ValidationResult validate(Map step, StepContext context) {
        def result = new ValidationResult(step.name ?: 'unnamed_step')
        
        // 检查必要字段
        if (!step.name) {
            result.addError('步骤缺少 name 字段')
        }
        
        if (!step.type) {
            result.addError('步骤缺少 type 字段')
            return result
        }
        
        // 检查步骤类型是否支持
        if (!STEP_REQUIREMENTS.containsKey(step.type)) {
            result.addError("不支持的步骤类型: ${step.type}，支持的类型: ${STEP_REQUIREMENTS.keySet().join(', ')}")
            return result
        }
        
        // 检查必需参数
        def requiredParams = STEP_REQUIREMENTS[step.type]
        if (requiredParams) {
            def params = step.params ?: [:]
            requiredParams.each { param ->
                if (!params.containsKey(param) && !step.containsKey(param)) {
                    result.addError("步骤 ${step.type} 缺少必需参数: ${param}")
                }
            }
        }
        
        // 特殊检查：shell 步骤需要 command 或 script
        if (step.type == 'shell') {
            def params = step.params ?: [:]
            if (!params.command && !params.script) {
                result.addError("shell 步骤必须提供 command 或 script 参数")
            }
        }
        
        // 检查重试配置
        if (step.retry != null) {
            if (!(step.retry instanceof Integer) || step.retry < 0) {
                result.addError("retry 必须是正整数")
            }
        }
        
        // 检查超时配置
        if (step.timeout != null) {
            if (!(step.timeout instanceof Integer) || step.timeout < 0) {
                result.addError("timeout 必须是正整数（分钟）")
            }
        }
        
        // 验证条件表达式
        if (step.when != null && !(step.when instanceof Closure) && !(step.when instanceof Boolean)) {
            result.addError("when 必须是闭包或布尔值")
        }
        
        result.valid = result.errors.isEmpty()
        return result
    }
    
    // 批量验证步骤
    List<ValidationResult> validateAll(List steps, StepContext context) {
        return steps.collect { step -> validate(step, context) }
    }
    
    // 验证结果类
    static class ValidationResult implements Serializable {
        String stepName
        boolean valid = true
        List<String> errors = []
        List<String> warnings = []
        
        ValidationResult(String stepName) {
            this.stepName = stepName
        }
        
        void addError(String error) {
            errors.add(error)
            valid = false
        }
        
        void addWarning(String warning) {
            warnings.add(warning)
        }
        
        String toString() {
            def sb = new StringBuilder()
            sb.append("步骤 [${stepName}]: ${valid ? '✅ 有效' : '❌ 无效'}\n")
            errors.each { sb.append("  - 错误: ${it}\n") }
            warnings.each { sb.append("  - 警告: ${it}\n") }
            return sb.toString()
        }
    }
}