// src/test/java/org/devops/debug/DependencyCheck.java
package test.java.org.devops.debug;

public class DependencyCheck {
    public static void main(String[] args) {
        try {
            Class.forName("groovy.lang.Binding");
            System.out.println("✅ groovy.lang.Binding found!");
            
            Class.forName("groovy.lang.GroovyShell");
            System.out.println("✅ groovy.lang.GroovyShell found!");
            
            System.out.println("Groovy dependencies are correctly loaded.");
        } catch (ClassNotFoundException e) {
            System.err.println("❌ Groovy class not found: " + e.getMessage());
        }
    }
}