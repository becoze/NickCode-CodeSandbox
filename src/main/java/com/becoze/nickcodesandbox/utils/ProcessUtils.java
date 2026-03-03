package com.becoze.nickcodesandbox.utils;

import cn.hutool.core.util.StrUtil;
import com.becoze.nickcodesandbox.model.ProcessExecuteMessage;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.StopWatch;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class ProcessUtils {
    public static ProcessExecuteMessage runProcessAndGetMessage(Process runProcess, String operationName) {
        ProcessExecuteMessage executeMessage = new ProcessExecuteMessage();

        try {
            StopWatch stopWatch = new StopWatch();
            stopWatch.start();
            // 2.2 Get process output string
            int exitCode = runProcess.waitFor();
            executeMessage.setExitCode(exitCode);
            if (exitCode == 0) {
                /*
                 * When  Success
                 */
                System.out.println(operationName + "success");
                // Get process output from InputStream
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(runProcess.getInputStream()));
                List<String> successOutputStrList = new ArrayList<>();
                // Get line by line
                String successCompileOutputLine;
                while ((successCompileOutputLine = bufferedReader.readLine()) != null) {
                    successOutputStrList.add(successCompileOutputLine);
                }
                executeMessage.setMessage(StringUtils.join(successOutputStrList, "\n"));
            } else {
                /*
                 * When Fail
                 */
                System.out.println(operationName + "failed, error code: " + exitCode);
                // Get process error output from InputStream
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(runProcess.getInputStream()));
                List<String> successOutputStrList = new ArrayList<>();
                // Get line by line
                String successCompileOutputLine;
                while ((successCompileOutputLine = bufferedReader.readLine()) != null) {
                    successOutputStrList.add(successCompileOutputLine);
                }
                executeMessage.setMessage(StringUtils.join(successOutputStrList, "\n"));

                // Get process error output from ErrorStream
                BufferedReader errorBufferedReader = new BufferedReader(new InputStreamReader(runProcess.getErrorStream()));
                List<String> errorOutputStrList = new ArrayList<>();
                // Get line by line
                String errorCompileOutputLine;
                while ((errorCompileOutputLine = errorBufferedReader.readLine()) != null) {
                    errorOutputStrList.add(errorCompileOutputLine);
                }
                executeMessage.setErrorMessage(StringUtils.join(errorOutputStrList, "\n"));
            }
            stopWatch.stop();
            executeMessage.setTime(stopWatch.getLastTaskTimeMillis());
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
        return executeMessage;
    }

    public static ProcessExecuteMessage runInteractProcessAndGetMessage(Process runProcess, String operationName, String args) {
        ProcessExecuteMessage executeMessage = new ProcessExecuteMessage();

        try {
            InputStream inputStream = runProcess.getInputStream();
            OutputStream outputStream = runProcess.getOutputStream();

            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(outputStream);
            String[] s = args.split(" ");
            String joinedArgs = StrUtil.join("\n", s) + "\n";
            outputStreamWriter.write(joinedArgs);
            outputStreamWriter.flush();
            // Get process output from InputStream
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
            List<String> successOutputStrList = new ArrayList<>();
            // Get line by line
            String successCompileOutputLine;
            while ((successCompileOutputLine = bufferedReader.readLine()) != null) {
                successOutputStrList.add(successCompileOutputLine);
            }
            executeMessage.setMessage(StringUtils.join(successOutputStrList, "\n"));
            // Close processes
            outputStreamWriter.close();
            outputStream.close();
            inputStream.close();
            runProcess.destroy();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return executeMessage;
    }
}
