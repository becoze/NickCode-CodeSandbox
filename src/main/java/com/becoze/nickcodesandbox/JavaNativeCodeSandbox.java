package com.becoze.nickcodesandbox;

import cn.hutool.core.date.StopWatch;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.dfa.FoundWord;
import cn.hutool.dfa.WordTree;
import com.becoze.nickcodesandbox.model.ExecuteCodeRequest;
import com.becoze.nickcodesandbox.model.ExecuteCodeResponse;
import com.becoze.nickcodesandbox.model.JudgeInfo;
import com.becoze.nickcodesandbox.model.ProcessExecuteMessage;
import com.becoze.nickcodesandbox.security.DefaultSecurityManager;
import com.becoze.nickcodesandbox.security.DenySecurityManager;
import com.becoze.nickcodesandbox.utils.ProcessUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class JavaNativeCodeSandbox implements CodeSandbox {

    private static final String GLOBAL_CODE_DIR = "tempCode";
    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";
    private static final String SECURITY_MANAGER_PATH = "src/main/resources/security";
    private static final String SECURITY_MANAGER_CLASS_NAME = "MySecurityManager";

    private static final long TIME_OUT = 6000L;
    private static final String MAX_MEMORY = "256m";
    private static final List<String> exeBlackList = Arrays.asList("Files", "exec");
    private static final WordTree WORD_TREE;
    static {
        // init word tree
        WORD_TREE = new WordTree();
        WORD_TREE.addWords(exeBlackList);
    }

    public static void main(String[] args) {
        JavaNativeCodeSandbox javaNativeCodeSandbox = new JavaNativeCodeSandbox();
        ExecuteCodeRequest executeCodeRequest = new ExecuteCodeRequest();
        executeCodeRequest.setInputList(Arrays.asList("1 2", "3 4"));
        String code = ResourceUtil.readStr("testResources/okCode/Main.java", StandardCharsets.UTF_8);
//        String code = ResourceUtil.readStr("testResources/Main.java", StandardCharsets.UTF_8);
        executeCodeRequest.setCode(code);
        executeCodeRequest.setLanguage("java");
        ExecuteCodeResponse executeCodeResponse = javaNativeCodeSandbox.executeCode(executeCodeRequest);
        System.out.println(executeCodeResponse);
    }

    /**
     * Executes the provided Java code by compiling and running it in a controlled environment.
     *
     * @param executeCodeRequest The request containing the code to execute, input list, and language specification
     * @return ExecuteCodeResponse The result of code execution (currently returns null, implementation pending)
     */
    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
//        System.setSecurityManager(new DenySecurityManager());

        // Extract necessary information from the request
        List<String> inputList = executeCodeRequest.getInputList();
        String code = executeCodeRequest.getCode();
        String language = executeCodeRequest.getLanguage();

        // 0. Auth user code
//        FoundWord foundWord = WORD_TREE.matchWord(code);
//        if (foundWord != null) {
//            System.out.println("Found prohibited word: " + foundWord.getFoundWord());
//            return null;
//        }

        // 1. Save user code to file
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

        // 2. Compile user code
        String compileCmd = String.format("javac -encoding utf-8 %s", userCodeFile.getAbsolutePath());
        try {
            Process compileProcess = Runtime.getRuntime().exec(compileCmd);
            ProcessExecuteMessage executeMessage = ProcessUtils.runProcessAndGetMessage(compileProcess, "Compile");
            System.out.println(executeMessage);
        } catch (Exception e) {
            return getErrorResponse(e);
        }

        // 3. Execute user code
        List<ProcessExecuteMessage> executeMessageList = new ArrayList<>();
        for (String inputArgs : inputList) {
            StopWatch stopWatch = new StopWatch();
            // Command for Chinese and other language encoding
            // ("java -Xmx256m -Dfile.encoding=UTF-8 -cp %s Main %s", userCodeParentPath, inputArgs)
            String executeCmd = String.format("java -Xmx%s -cp %s;%s -Djava.security.manager=%s Main %s", MAX_MEMORY, userCodeParentPath, SECURITY_MANAGER_PATH, SECURITY_MANAGER_CLASS_NAME, inputArgs);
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
                return getErrorResponse(e);
            }
        }

        // 4. Organize response data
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


        // 5. Clean temp file
        if (userCodeFile.getParentFile() != null) {
            boolean del = FileUtil.del(userCodeParentPath);
            System.out.println("Delete" + (del ? "success" : "fail"));
        }

        return executeCodeResponse;
    }

    /**
     * Creates an error response for code execution failures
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
