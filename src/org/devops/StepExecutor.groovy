// src/org/devops/StepExecutor.groovy
package org.devops

class StepExecutor {
    
    // 执行步骤
    ExecutionResult execute(Map step, StepContext context, script) {
        def result = new ExecutionResult(step.name)
        def startTime = System.currentTimeMillis()
        
        try {
            context.addLog("开始执行步骤: ${step.name}")
            
            // 检查执行条件
            if (!shouldExecute(step, context, script)) {
                context.addLog("跳过步骤: ${step.name} (条件不满足)")
                result.skipped = true
                return result
            }
            
            // 获取参数
            def params = step.params ?: [:]
            def retryCount = step.retry ?: 0
            def retryDelay = step.retryDelay ?: 5
            
            // 执行步骤（支持重试）
            def success = false
            def attempts = 0
            def lastError = null
            
            while (attempts <= retryCount && !success) {
                attempts++
                try {
                    if (attempts > 1) {
                        context.addLog("第 ${attempts} 次尝试执行...")
                        script.sleep(retryDelay)
                    }
                    
                    // 根据步骤类型执行
                    executeByType(step.type, params, context, script)
                    
                    success = true
                    result.success = true
                    
                } catch (Exception e) {
                    lastError = e
                    context.addLog("尝试 ${attempts}/${retryCount + 1} 失败: ${e.message}")
                    
                    if (attempts > retryCount) {
                        throw e  // 超过重试次数，抛出异常
                    }
                }
            }
            
        } catch (Exception e) {
            result.success = false
            result.error = e.message
            context.addLog("❌ 步骤执行失败: ${e.message}")
            
            if (!step.ignoreFailure) {
                throw e
            } else {
                context.addLog("忽略失败，继续执行")
            }
            
        } finally {
            result.duration = System.currentTimeMillis() - startTime
            context.addLog("步骤完成，耗时: ${result.duration}ms")
        }
        
        return result
    }
    
    private boolean shouldExecute(Map step, StepContext context, script) {
        // 检查 when 条件
        if (step.when != null) {
            if (step.when instanceof Closure) {
                // 在脚本上下文中执行闭包
                def result = step.when.delegate = script
                return step.when.call()
            } else if (step.when instanceof Boolean) {
                return step.when
            }
        }
        
        // 检查 ifEnabled 标志
        if (step.ifEnabled != null) {
            return step.ifEnabled
        }
        
        return true
    }
    
    private void executeByType(String type, Map params, StepContext context, script) {
        switch(type) {
            case 'git':
                gitStep(params, context, script)
                break
            case 'maven':
                mavenStep(params, context, script)
                break
            case 'gradle':
                gradleStep(params, context, script)
                break
            case 'sonar':
                sonarStep(params, context, script)
                break
            case 'docker':
                dockerStep(params, context, script)
                break
            case 'kubernetes':
                kubernetesStep(params, context, script)
                break
            case 'shell':
                shellStep(params, context, script)
                break
            case 'http':
                httpStep(params, context, script)
                break
            case 'nodejs':
                nodejsStep(params, context, script)
                break
            case 'python':
                pythonStep(params, context, script)
                break
            case 'parallel':
                parallelStep(params, context, script)
                break
            case 'stage':
                stageStep(params, context, script)
                break
            default:
                script.error "未知的步骤类型: ${type}"
        }
    }
    
    // ========== 具体步骤实现 ==========
    
    private void gitStep(Map params, StepContext context, script) {
        def url = params.url ?: script.env.GIT_URL
        def branch = params.branch ?: 'main'
        def credentialsId = params.credentialsId
        def submodules = params.submodules ?: false
        
        script.checkout([
            $class: 'GitSCM',
            branches: [[name: branch]],
            userRemoteConfigs: [[url: url, credentialsId: credentialsId]],
            extensions: submodules ? [[$class: 'SubmoduleOption']] : []
        ])
        
        // 保存检出信息到上下文
        context.shareData('git_commit', script.sh(returnStdout: true, script: 'git rev-parse HEAD').trim())
        context.shareData('git_branch', branch)
        
        context.addLog("Git检出完成: ${url} @ ${branch}")
    }
    
    private void mavenStep(Map params, StepContext context, script) {
        def goals = params.goals ?: 'clean install'
        def mavenHome = params.mavenHome ?: 'maven'
        def jdk = params.jdk ?: '11'
        def settingsId = params.settingsId
        def profiles = params.profiles ?: []
        
        // 设置 JDK 和 Maven 工具
        script.tool(name: jdk, type: 'jdk')
        script.tool(name: mavenHome, type: 'maven')
        
        // 构建 Maven 命令
        def cmd = "mvn ${goals}"
        
        if (settingsId) {
            cmd += " -s ${script.tool(name: settingsId, type: 'mavenSettings')}"
        }
        
        if (profiles) {
            cmd += " -P${profiles.join(',')}"
        }
        
        if (params.threads) {
            cmd += " -T ${params.threads}"
        }
        
        if (params.batchMode) {
            cmd += " -B"
        }
        
        script.sh cmd
        
        // 收集测试报告
        if (params.collectReports) {
            script.junit testResults: 'target/surefire-reports/*.xml'
        }
        
        context.addLog("Maven执行完成: ${goals}")
    }
    
    private void gradleStep(Map params, StepContext context, script) {
        def tasks = params.tasks ?: 'build'
        def gradleVersion = params.gradleVersion ?: '7.0'
        
        script.sh "./gradlew ${tasks}"
        context.addLog("Gradle执行完成: ${tasks}")
    }
    
    private void sonarStep(Map params, StepContext context, script) {
        def projectKey = params.projectKey
        if (!projectKey) {
            script.error "Sonar步骤必须提供 projectKey"
        }
        
        def hostUrl = params.hostUrl ?: 'http://sonarqube:9000'
        def token = params.token ?: ''
        def branch = params.branch ?: script.env.BRANCH_NAME
        
        script.withSonarQubeEnv('SonarQube') {
            script.sh """
                mvn sonar:sonar \
                    -Dsonar.projectKey=${projectKey} \
                    -Dsonar.projectName=${params.projectName ?: projectKey} \
                    -Dsonar.host.url=${hostUrl} \
                    -Dsonar.branch.name=${branch} \
                    -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml \
                    ${token ? "-Dsonar.login=${token}" : ''}
            """
        }
        
        // 等待质量门禁结果
        if (params.waitForQualityGate) {
            script.timeout(time: 1, unit: 'HOURS') {
                script.def qg = script.waitForQualityGate()
                if (qg.status != 'OK') {
                    script.error "SonarQube 质量门禁未通过: ${qg.status}"
                }
            }
        }
        
        context.shareData('sonar_project_key', projectKey)
        context.addLog("Sonar扫描完成: ${projectKey}")
    }
    
    private void dockerStep(Map params, StepContext context, script) {
        def dockerfile = params.dockerfile ?: 'Dockerfile'
        def tags = params.tags ?: ['latest']
        def registry = params.registry
        def buildArgs = params.buildArgs ?: ''
        def contextDir = params.context ?: '.'
        def cacheFrom = params.cacheFrom ?: []
        
        // 登录到镜像仓库
        if (registry && params.registryCreds) {
            script.docker.withRegistry("https://${registry}", params.registryCreds) {
                buildAndPush()
            }
        } else {
            buildAndPush()
        }
    }

    void buildAndPush() {
            // 构建镜像
            tags.each { tag ->
                def imageName = registry ? "${registry}/${tag}" : tag
                
                // 构建命令
                def buildCmd = "docker build -f ${dockerfile}"
                
                if (cacheFrom) {
                    cacheFrom.each { cacheImage ->
                        buildCmd += " --cache-from ${cacheImage}"
                    }
                }
                
                if (buildArgs) {
                    buildCmd += " ${buildArgs}"
                }
                
                buildCmd += " -t ${imageName} ${contextDir}"
                
                script.sh buildCmd
                context.addLog("Docker镜像构建完成: ${imageName}")
                
                // 推送镜像
                if (params.push) {
                    script.sh "docker push ${imageName}"
                    context.addLog("Docker镜像推送完成: ${imageName}")
                    
                    // 保存镜像信息
                    context.addArtifact("docker_image_${tag}", imageName)
                }
            }
        }
    
    private void kubernetesStep(Map params, StepContext context, script) {
        def action = params.action ?: 'apply'
        def manifest = params.manifest
        def namespace = params.namespace ?: 'default'
        def kubeconfig = params.kubeconfig
        def waitForReady = params.waitForReady ?: false
        
        if (!manifest) {
            script.error "Kubernetes步骤必须提供 manifest"
        }
        
        // 处理模板变量替换
        if (params.variables) {
            script.withEnv(params.variables.collect { k, v -> "${k}=${v}" }) {
                script.sh "envsubst < ${manifest} > ${manifest}.processed"
                manifest = "${manifest}.processed"
            }
        }
        
        // 设置 kubeconfig
        def kubectlCmd = "kubectl"
        if (kubeconfig) {
            kubectlCmd = "KUBECONFIG=${kubeconfig} ${kubectlCmd}"
        }
        
        // 执行 kubectl 命令
        if (action == 'apply' || action == 'create') {
            script.sh "${kubectlCmd} -n ${namespace} apply -f ${manifest}"
        } else if (action == 'delete') {
            script.sh "${kubectlCmd} -n ${namespace} delete -f ${manifest}"
        } else if (action == 'get') {
            script.sh "${kubectlCmd} -n ${namespace} get -f ${manifest}"
        } else if (action == 'rollout') {
            script.sh "${kubectlCmd} -n ${namespace} rollout status -f ${manifest}"
        }
        
        // 等待资源就绪
        if (waitForReady && (action == 'apply' || action == 'create')) {
            script.sh "${kubectlCmd} -n ${namespace} wait --for=condition=ready --timeout=300s -f ${manifest}"
        }
        
        context.addLog("Kubernetes操作完成: ${action} ${manifest}")
    }
    
    private void shellStep(Map params, StepContext context, script) {
        def command = params.command
        def script_file = params.script
        
        // 设置工作目录
        def dir = params.dir ?: '.'
        
        script.dir(dir) {
            if (command) {
                def output = script.sh(returnStdout: params.captureOutput, script: command)
                if (params.captureOutput && output) {
                    context.shareData('shell_output', output.trim())
                }
            } else if (script_file) {
                script.sh script_file
            } else {
                script.error "Shell步骤必须提供 command 或 script"
            }
        }
        
        context.addLog("Shell命令执行完成")
    }
    
    private void httpStep(Map params, StepContext context, script) {
        def url = params.url
        def method = params.method ?: 'GET'
        def headers = params.headers ?: [:]
        def body = params.body
        def validStatusCodes = params.validStatusCodes ?: [200]
        
        if (!url) {
            script.error "HTTP步骤必须提供 url"
        }
        
        def response = script.httpRequest(
            url: url,
            httpMode: method,
            requestBody: body,
            customHeaders: headers.collect { k, v -> [name: k, value: v] },
            validResponseCodes: validStatusCodes.join(',')
        )
        
        // 保存响应内容
        if (params.saveResponse) {
            context.shareData('http_response', response.content)
        }
        
        context.addLog("HTTP请求完成: ${method} ${url} (状态: ${response.status})")
    }
    
    private void nodejsStep(Map params, StepContext context, script) {
        def script_file = params.script
        def nodeVersion = params.nodeVersion ?: '16'
        def installDeps = params.installDeps ?: true
        
        script.nodejs(nodeJSInstallationName: "nodejs-${nodeVersion}") {
            if (installDeps) {
                script.sh 'npm install'
            }
            
            if (script_file) {
                script.sh "node ${script_file}"
            } else if (params.command) {
                script.sh "node -e '${params.command}'"
            }
        }
        
        context.addLog("Node.js执行完成")
    }
    
    private void pythonStep(Map params, StepContext context, script) {
        def script_file = params.script
        def pythonVersion = params.pythonVersion ?: '3'
        def requirements = params.requirements ?: false
        
        script.sh """
            python${pythonVersion} -m venv venv
            source venv/bin/activate
            ${requirements ? 'pip install -r requirements.txt' : ''}
            ${script_file ? "python ${script_file}" : "python -c '${params.command}'"}
        """
        
        context.addLog("Python执行完成")
    }
    
    private void parallelStep(Map params, StepContext context, script) {
        def steps = params.steps
        if (!steps) {
            script.error "parallel 步骤必须提供 steps 参数"
        }
        
        def parallelTasks = [:]
        steps.eachWithIndex { subStep, index ->
            def taskName = subStep.name ?: "parallel_task_${index}"
            parallelTasks[taskName] = {
                // 为每个并行任务创建独立的上下文
                def taskContext = new StepContext(context.getAll())
                execute(subStep, taskContext, script)
            }
        }
        
        script.parallel(parallelTasks)
        context.addLog("并行步骤执行完成")
    }
    
    private void stageStep(Map params, StepContext context, script) {
        def steps = params.steps
        if (!steps) {
            script.error "stage 步骤必须提供 steps 参数"
        }
        
        steps.each { subStep ->
            execute(subStep, context, script)
        }
        
        context.addLog("串行阶段执行完成")
    }
    
    // 执行结果类
    static class ExecutionResult implements Serializable {
        String stepName
        boolean success = false
        boolean skipped = false
        String error
        long duration
        
        ExecutionResult(String stepName) {
            this.stepName = stepName
        }
        
        String toString() {
            if (skipped) return "⏭️ [${stepName}] 已跳过"
            if (success) return "✅ [${stepName}] 成功 (${duration}ms)"
            return "❌ [${stepName}] 失败: ${error}"
        }
    }
}