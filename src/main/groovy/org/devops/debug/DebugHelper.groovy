// src/main/groovy/org/devops/debug/DebugHelper.groovy
package org.devops.debug

import org.devops.StepContext
import org.devops.StepExecutor
import org.devops.StepValidator
import org.devops.PipelineBuilder

/**
 * 调试辅助类，用于在 Groovy 环境中测试共享库
 */
class DebugHelper {
    
    static void main(String[] args) {
        println "DebugHelper 启动..."
        
        def context = new StepContext([workspace: '.'])
        def validator = new StepValidator()
        def executor = new StepExecutor()
        def builder = new PipelineBuilder(validator, executor, context)
        
        // 创建模拟脚本对象
        def mockScript = new MockScript()
        
        // 创建测试步骤
        def steps = [
            [
                name: '测试步骤1',
                type: 'git',
                params: [branch: 'main']
            ]
        ]
        
        // 执行构建
        builder.build(steps, mockScript)
    }
    
    /**
     * 模拟 Jenkins 脚本环境
     */
    static class MockScript {
        def env = [BRANCH_NAME: 'main', BUILD_NUMBER: '123']
        
        def echo(message) { 
            println "[MOCK] echo: $message" 
        }
        
        def sh(command) { 
            println "[MOCK] sh: $command" 
        }
        
        def error(message) { 
            throw new Exception(message)
        }
        
        def dir(path, closure) {
            println "[MOCK] cd $path"
            closure()
        }
        
        def withEnv(env, closure) {
            println "[MOCK] withEnv: $env"
            closure()
        }
    }
}