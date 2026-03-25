package com.becoze.nickcodesandbox.controller;

import com.becoze.nickcodesandbox.JavaNativeCodeSandbox;
import com.becoze.nickcodesandbox.model.ExecuteCodeRequest;
import com.becoze.nickcodesandbox.model.ExecuteCodeResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@RestController("/")
public class MainController {
    // TODO Change to your own pass KEY!!!
    private static final String AUTH_REQUEST_KEY = "test";
    private static final String AUTH_REQUEST_HEADER = "auth";
    @Resource
    private JavaNativeCodeSandbox javaNativeCodeSandbox;

    @GetMapping("/health")
    public String healthCheck() {
        return "OK";
    }

    @PostMapping("/executeCode")
    ExecuteCodeResponse executeCode(@RequestBody ExecuteCodeRequest executeCodeRequest, HttpServletRequest request,
                                    HttpServletResponse response){
        String authHeader = request.getHeader(AUTH_REQUEST_HEADER);
        if (!AUTH_REQUEST_KEY.equals(authHeader)) {
            response.setStatus(403);
            return null;
        }
        if (executeCodeRequest == null) {
            throw new RuntimeException("executeCodeRequest is null");
        }
        return javaNativeCodeSandbox.executeCode(executeCodeRequest);
    }
}
