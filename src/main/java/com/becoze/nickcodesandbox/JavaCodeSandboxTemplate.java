package com.becoze.nickcodesandbox;

import cn.hutool.core.date.StopWatch;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.dfa.WordTree;
import com.becoze.nickcodesandbox.model.ExecuteCodeRequest;
import com.becoze.nickcodesandbox.model.ExecuteCodeResponse;
import com.becoze.nickcodesandbox.model.JudgeInfo;
import com.becoze.nickcodesandbox.model.ProcessExecuteMessage;
import com.becoze.nickcodesandbox.utils.ProcessUtils;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Slf4j
public abstract class JavaCodeSandboxTemplate implements CodeSandbox{
    private static final String GLOBAL_CODE_DIR = "tempCode";
    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";
    private static final long TIME_OUT = 6000L;
    private static final String MAX_MEMORY = "256m";

    /**
     * Executes the provided Java code by compiling and running it in a controlled environment.
     *
     * @param executeCodeRequest The request containing the code to execute, input list, and language specification
     * @return ExecuteCodeResponse The result of code execution (currently returns null, implementation pending)
     */
    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        // Extract necessary information from the request
        List<String> inputList = executeCodeRequest.getInputList();
        String code = executeCodeRequest.getCode();
        String language = executeCodeRequest.getLanguage();
        // 1. save user code to file
        File userCodeFile = saveCodeToFile(code);

        // 2. Compile user code
        ProcessExecuteMessage compileFileExeMessage = compileCode(userCodeFile);
        System.out.println(compileFileExeMessage);

        // 3. Execute user code
        List<ProcessExecuteMessage> executeMessagesList = executeCode(userCodeFile, inputList);

        // 4. Organize response data
        ExecuteCodeResponse executeCodeResponse = getExecuteCodeResponse(executeMessagesList);

        // 5. Clean temp file
        boolean b = clearFile(userCodeFile);
        if (!b) {
            log.error("Clear file fail, userCodeFile = {}", userCodeFile.getAbsolutePath());
        }

        return executeCodeResponse;
    }

    /**
     * 1. Save the user Java code to a file.
     * @param code user code
     * @return
     */
    public File saveCodeToFile(String code) {
        String userDir = System.getProperty("user.dir");    // user.dir = xxx [it's name]
        String globalCodeDir = userDir + File.separator + GLOBAL_CODE_DIR; // xxx/tempCode
        // Check if the "globalCodeDir" exists
        if (!FileUtil.exist(globalCodeDir)) {
            FileUtil.mkdir(globalCodeDir);
        }

        // Create a new directory for the user's code
        String userCodeParentPath = globalCodeDir + File.separator + UUID.randomUUID(); // xxx/tempCode/uuid
        String userCodePath = userCodeParentPath + File.separator + GLOBAL_JAVA_CLASS_NAME; // xxx/tempCode/uuid/Main.java
        File userCodeFile = FileUtil.writeString(code, userCodePath, StandardCharsets.UTF_8);
        return userCodeFile;
    }

    /**
     * 2. Compiles the provided Java code by executing the 'javac' command.
     * @param userCodeFile
     * @return
     */
    public ProcessExecuteMessage compileCode(File userCodeFile) {
        String compileCmd = String.format("javac -encoding utf-8 %s", userCodeFile.getAbsolutePath());
        try {
            Process compileProcess = Runtime.getRuntime().exec(compileCmd);
            ProcessExecuteMessage executeMessage = ProcessUtils.runProcessAndGetMessage(compileProcess, "Compile");
            if(executeMessage.getExitCode() != 0) {
                throw new RuntimeException("Compile Error");
            }
            return executeMessage;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 3. Executes the compiled Java code by executing the 'java' command.
     * @param userCodeFile
     * @param inputList
     * @return
     */
    public List<ProcessExecuteMessage> executeCode(File userCodeFile, List<String> inputList) {
        String userCodeParentPath = userCodeFile.getParentFile().getAbsolutePath();

        List<ProcessExecuteMessage> executeMessageList = new ArrayList<>();
        for (String inputArgs : inputList) {
            StopWatch stopWatch = new StopWatch();
            // Command for Chinese and other language encoding
            // ("java -Xmx256m -Dfile.encoding=UTF-8 -cp %s Main %s", userCodeParentPath, inputArgs)
//            String executeCmd = String.format("java -Xmx%s -cp %s;%s -Djava.security.manager=%s Main %s", MAX_MEMORY, userCodeParentPath, SECURITY_MANAGER_PATH, SECURITY_MANAGER_CLASS_NAME, inputArgs);
            String executeCmd = String.format("java -Xmx%s -cp %s Main %s", MAX_MEMORY, userCodeParentPath, inputArgs);
            try {
                Process executeProcess = Runtime.getRuntime().exec(executeCmd);
                new Thread(() -> {
                    try {
                        Thread.sleep(TIME_OUT);
                        executeProcess.destroy();
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }).start();
                ProcessExecuteMessage executeMessage = ProcessUtils.runProcessAndGetMessage(executeProcess, "Execute");
//                ProcessExecuteMessage executeMessage = ProcessUtils.runInteractProcessAndGetMessage(execureProcess, "Execute", inputArgs);
                System.out.println(executeMessage);
                executeMessageList.add(executeMessage);
            } catch (Exception e) {
                throw new RuntimeException("Execute-code Error");
            }
        }
        return executeMessageList;
    }

    /**
     * 4. Constructs an ExecuteCodeResponse object based on the execution results.
     * @param executeMessageList
     * @return
     */
    public ExecuteCodeResponse getExecuteCodeResponse(List<ProcessExecuteMessage> executeMessageList) {
        ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
        List<String> outputList = new ArrayList<>();
        long maxProcessTime = 0;
        // Check if there are any error messages in the execution results
        for (ProcessExecuteMessage executeMessage : executeMessageList) {
            String errorMessage = executeMessage.getErrorMessage();
            // Get error messages, set the status to 3 and break the loop
            if (StrUtil.isNotBlank(errorMessage)) {
                executeCodeResponse.setMessage(errorMessage);
                executeCodeResponse.setStatus(3);
                break;
            }
            outputList.add(executeMessage.getMessage());
            // Get the execution time of each process and return the highest execution time
            Long time = executeMessage.getTime();
            if (time != null) {
                maxProcessTime = Math.max(maxProcessTime, time);
            }
        }
        // Execute passed, set the status to 1
        if (outputList.size() == executeMessageList.size()) {
            executeCodeResponse.setStatus(1);
        }
        executeCodeResponse.setOutputList(outputList);
        JudgeInfo judgeInfo = new JudgeInfo();
        judgeInfo.setTime(maxProcessTime);
        executeCodeResponse.setJudgeInfo(judgeInfo);
        return executeCodeResponse;
    }

    /**
     * 5. Deletes the temporary file containing the user's code.
     * @param userCodeFile
     * @return
     */
    public boolean clearFile(File userCodeFile) {
        if (userCodeFile.getParentFile() != null) {
            String userCodeParentPath = userCodeFile.getParentFile().getAbsolutePath();
            boolean del = FileUtil.del(userCodeParentPath);
            System.out.println("Delete" + (del ? "success" : "fail"));
            return del;
        }
        return true;
    }

    /**
     * 6. Creates an error response for code execution failures
     *
     * @param e The exception that caused the error
     * @return ExecuteCodeResponse containing error information
     */
    private ExecuteCodeResponse getErrorResponse(Throwable e) {
        ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
        executeCodeResponse.setOutputList(new ArrayList<>());
        // Set error message from the exception
        executeCodeResponse.setMessage(e.getMessage());
        // Set status to 2 indicating error
        executeCodeResponse.setStatus(2);
        // Initialize empty JudgeInfo object
        executeCodeResponse.setJudgeInfo(new JudgeInfo());
        return executeCodeResponse;
    }






}
