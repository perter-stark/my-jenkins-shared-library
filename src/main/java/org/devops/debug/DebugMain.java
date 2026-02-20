// src/main/java/org/devops/debug/DebugMain.java
package main.java.org.devops.debug;

import groovy.lang.GroovyShell;
import groovy.lang.Binding;
import java.io.File;
import java.util.*;

/**
 * Jenkins Shared Library 调试入口类
 * 用于在本地模拟 Jenkins 环境，测试共享库代码
 */
public class DebugMain {
    
    public static void main(String[] args) {
        System.out.println("==========================================");
        System.out.println("Jenkins Shared Library 调试启动");
        System.out.println("==========================================");
        
        try {
            // 设置 Groovy 类路径，包含我们的共享库源码
            setupGroovyClasspath();
            
            // 创建 Groovy 绑定（模拟 Jenkins 环境变量和步骤）
            Binding binding = createJenkinsBinding();
            
            // 创建 Groovy Shell
            GroovyShell shell = new GroovyShell(binding);
            
            // 执行调试脚本
            executeDebugScript(shell);
            
        } catch (Exception e) {
            System.err.println("调试执行失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 设置 Groovy 类路径，包含共享库的 src 和 vars 目录
     */
    private static void setupGroovyClasspath() {
        // 获取项目根目录
        String userDir = System.getProperty("user.dir");
        System.out.println("项目根目录: " + userDir);
        
        // 添加 src 目录到类路径
        addToClasspath(userDir + "/src/main/groovy");
        addToClasspath(userDir + "/src");
        addToClasspath(userDir + "/vars");
        addToClasspath(userDir + "/resources");
        
        System.out.println("Groovy 类路径已设置");
    }
    
    /**
     * 添加目录到类路径
     */
    private static void addToClasspath(String path) {
        try {
            File dir = new File(path);
            if (dir.exists()) {
                System.out.println("添加类路径: " + dir.getAbsolutePath());
                // 使用 Groovy 的类加载器机制
                Thread.currentThread().getContextClassLoader()
                      .getClass().getMethod("addURL", java.net.URL.class)
                      .invoke(Thread.currentThread().getContextClassLoader(), 
                              dir.toURI().toURL());
            } else {
                System.out.println("警告: 目录不存在 " + path);
            }
        } catch (Exception e) {
            System.err.println("添加类路径失败: " + e.getMessage());
        }
    }
    
    /**
     * 创建模拟 Jenkins 环境的 Groovy 绑定
     */
    private static Binding createJenkinsBinding() {
        Binding binding = new Binding();
        
        // 模拟 Jenkins 环境变量
        Map<String, String> env = new HashMap<>();
        env.put("BRANCH_NAME", "main");
        env.put("JOB_NAME", "debug-job");
        env.put("BUILD_NUMBER", "42");
        env.put("WORKSPACE", System.getProperty("user.dir"));
        binding.setVariable("env", env);
        
        // 模拟 Jenkins Pipeline 步骤
        binding.setVariable("echo", new EchoStep());
        binding.setVariable("sh", new ShellStep());
        binding.setVariable("error", new ErrorStep());
        binding.setVariable("checkout", new CheckoutStep());
        
        // 模拟 currentBuild
        Map<String, Object> currentBuild = new HashMap<>();
        currentBuild.put("result", "SUCCESS");
        currentBuild.put("displayName", "#42");
        binding.setVariable("currentBuild", currentBuild);
        
        return binding;
    }
    
    /**
     * 执行调试脚本
     */
    private static void executeDebugScript(GroovyShell shell) {
        String debugScript = """
            // =========================================
            // Jenkins Shared Library 调试脚本
            // =========================================
            
            println "\\n📚 加载共享库组件..."
            
            // 导入共享库类
            try {
                println "正在导入 org.devops.StepContext..."
                Class stepContextClass = Class.forName("org.devops.StepContext")
                println "✅ StepContext 加载成功"
            } catch (Exception e) {
                println "❌ 加载 StepContext 失败: " + e.message
            }
            
            try {
                println "正在导入 org.devops.StepExecutor..."
                Class stepExecutorClass = Class.forName("org.devops.StepExecutor")
                println "✅ StepExecutor 加载成功"
            } catch (Exception e) {
                println "❌ 加载 StepExecutor 失败: " + e.message
            }
            
            try {
                println "正在导入 org.devops.StepValidator..."
                Class stepValidatorClass = Class.forName("org.devops.StepValidator")
                println "✅ StepValidator 加载成功"
            } catch (Exception e) {
                println "❌ 加载 StepValidator 失败: " + e.message
            }
            
            try {
                println "正在导入 org.devops.PipelineBuilder..."
                Class pipelineBuilderClass = Class.forName("org.devops.PipelineBuilder")
                println "✅ PipelineBuilder 加载成功"
            } catch (Exception e) {
                println "❌ 加载 PipelineBuilder 失败: " + e.message
            }
            
            println "\\n📋 测试 vars 目录中的全局函数..."
            
            // 测试 buildWithSteps 函数是否存在
            try {
                // 在 Groovy 中动态检查 buildWithSteps 是否可用
                def buildWithStepsExists = this.metaClass.respondsTo(this, 'buildWithSteps')
                if (buildWithStepsExists) {
                    println "✅ buildWithSteps 函数可用"
                } else {
                    println "⚠️ buildWithSteps 函数未找到，这是正常的，因为它需要 Jenkins 环境"
                }
            } catch (Exception e) {
                println "❌ 检查 buildWithSteps 失败: " + e.message
            }
            
            println "\\n🔧 测试共享库核心功能..."
            
            // 创建测试步骤列表
            def testSteps = [
                [
                    name: 'Git检出',
                    type: 'git',
                    params: [branch: 'main', url: 'https://github.com/test/repo.git']
                ],
                [
                    name: '构建',
                    type: 'gradle',
                    params: [tasks: 'build', jdk: '11']
                ]
            ]
            
            println "测试步骤定义:"
            testSteps.eachWithIndex { step, i ->
                println "  ${i+1}. ${step.name} (${step.type})"
            }
            
            println "\\n🎉 调试环境初始化完成！"
            println "现在你可以设置断点并调试共享库代码了。"
            println "=========================================="
            
            // 这里可以添加更多测试代码
            return "调试完成"
        """;
        
        try {
            Object result = shell.evaluate(debugScript);
            System.out.println("调试脚本执行结果: " + result);
        } catch (Exception e) {
            System.err.println("调试脚本执行失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // =====================================================
    // 模拟 Jenkins 步骤的 Java 类
    // =====================================================
    
    /**
     * 模拟 echo 步骤
     */
    public static class EchoStep {
        public Object call(Object message) {
            System.out.println("[echo] " + message);
            return null;
        }
    }
    
    /**
     * 模拟 sh 步骤
     */
    public static class ShellStep {
        public Object call(Object command) {
            System.out.println("[sh] 执行命令: " + command);
            return null;
        }
    }
    
    /**
     * 模拟 error 步骤
     */
    public static class ErrorStep {
        public Object call(Object message) {
            System.err.println("[error] " + message);
            return null;
        }
    }
    
    /**
     * 模拟 checkout 步骤
     */
    public static class CheckoutStep {
        public Object call(Object config) {
            System.out.println("[checkout] 检出代码: " + config);
            return null;
        }
    }
}