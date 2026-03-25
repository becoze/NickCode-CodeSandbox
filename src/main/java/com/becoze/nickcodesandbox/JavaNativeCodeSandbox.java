package com.becoze.nickcodesandbox;

import com.becoze.nickcodesandbox.model.ExecuteCodeRequest;
import com.becoze.nickcodesandbox.model.ExecuteCodeResponse;
import org.springframework.stereotype.Component;


/**
 * JavaNativeCodeSandbox is a class that extends JavaCodeSandboxTemplate
 * and provides a native implementation for code execution in a sandboxed environment.
 */
@Component
public class JavaNativeCodeSandbox extends JavaCodeSandboxTemplate {
    /**
     * Executes the provided code within a sandboxed environment.
     * This method overrides the executeCode method from the parent class JavaCodeSandboxTemplate.
     *
     * @param executeCodeRequest The request containing the code to be executed
     * @return ExecuteCodeResponse containing the execution results
     */
    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        // Delegates the execution to the parent class's executeCode method
        return super.executeCode(executeCodeRequest);
    }
}
