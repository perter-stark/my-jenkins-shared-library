// test/Jenkinsfile.test
@Library('my-jenkins-shared-library') _

// 定义测试步骤
def steps = [
    [
        name: '代码检出',
        type: 'git',
        params: [branch: 'main']
    ],
    [
        name: '构建',
        type: 'gradle',
        params: [tasks: 'build']
    ],
    [
        name: '测试',
        type: 'gradle',
        params: [tasks: 'test']
    ]
]

// 调用共享库
buildWithSteps(steps: steps)