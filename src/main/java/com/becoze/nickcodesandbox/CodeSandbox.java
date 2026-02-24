package com.becoze.nickcodesandbox;

import com.becoze.nickcodesandbox.model.ExecuteCodeRequest;
import com.becoze.nickcodesandbox.model.ExecuteCodeResponse;

public interface CodeSandbox {
    ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest);
}