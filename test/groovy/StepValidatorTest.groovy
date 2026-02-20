// test/groovy/StepValidatorTest.groovy
import org.devops.StepValidator
import org.devops.StepContext
import org.junit.Before
import org.junit.Test
import static org.junit.Assert.*

class StepValidatorTest {
    
    private StepValidator validator
    private StepContext context
    
    @Before
    void setUp() {
        validator = new StepValidator()
        context = new StepContext()
    }
    
    @Test
    void testValidGitStep() {
        def step = [
            name: '代码检出',
            type: 'git',
            params: [branch: 'main']
        ]
        
        def result = validator.validate(step, context)
        assertTrue(result.valid)
        assertTrue(result.errors.isEmpty())
    }
    
    @Test
    void testInvalidStepWithoutName() {
        def step = [
            type: 'git',
            params: [branch: 'main']
        ]
        
        def result = validator.validate(step, context)
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains('name') })
    }
    
    @Test
    void testInvalidStepWithoutType() {
        def step = [
            name: '代码检出',
            params: [branch: 'main']
        ]
        
        def result = validator.validate(step, context)
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains('type') })
    }
    
    @Test
    void testUnsupportedStepType() {
        def step = [
            name: '未知步骤',
            type: 'unsupported',
            params: [:]
        ]
        
        def result = validator.validate(step, context)
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains('不支持') })
    }
    
    @Test
    void testMavenStepMissingRequiredParams() {
        def step = [
            name: 'Maven构建',
            type: 'maven',
            params: [:]  // 缺少 goals
        ]
        
        def result = validator.validate(step, context)
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains('goals') })
    }
    
    @Test
    void testShellStepMissingCommandAndScript() {
        def step = [
            name: 'Shell命令',
            type: 'shell',
            params: [:]  // 缺少 command 和 script
        ]
        
        def result = validator.validate(step, context)
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains('command 或 script') })
    }
    
    @Test
    void testValidRetryConfig() {
        def step = [
            name: '重试步骤',
            type: 'shell',
            retry: 3,
            params: [command: 'echo hello']
        ]
        
        def result = validator.validate(step, context)
        assertTrue(result.valid)
    }
    
    @Test
    void testInvalidRetryConfig() {
        def step = [
            name: '重试步骤',
            type: 'shell',
            retry: -1,  // 负数
            params: [command: 'echo hello']
        ]
        
        def result = validator.validate(step, context)
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains('正整数') })
    }
}