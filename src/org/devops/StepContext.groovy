// src/org/devops/StepContext.groovy
package org.devops

class StepContext implements Serializable {
    
    private Map<String, Object> data = [:]
    private Map<String, Object> artifacts = [:]
    private List<String> logs = []
    
    StepContext(Map initialData = [:]) {
        this.data.putAll(initialData)
    }
    
    // 存储数据
    void set(String key, Object value) {
        data[key] = value
    }
    
    // 获取数据
    Object get(String key) {
        return data[key]
    }
    
    // 获取所有数据
    Map getAll() {
        return Collections.unmodifiableMap(data)
    }
    
    // 存储构建产物信息
    void addArtifact(String name, String path) {
        artifacts[name] = path
    }
    
    // 获取所有产物
    Map getArtifacts() {
        return Collections.unmodifiableMap(artifacts)
    }
    
    // 添加日志
    void addLog(String message) {
        logs.add("[${new Date().format('HH:mm:ss')}] ${message}")
    }
    
    // 获取日志
    List<String> getLogs() {
        return Collections.unmodifiableList(logs)
    }
    
    // 在步骤之间共享数据
    void shareData(String key, Object value) {
        data["shared_${key}"] = value
    }
    
    // 获取共享数据
    Object getSharedData(String key) {
        return data["shared_${key}"]
    }
}