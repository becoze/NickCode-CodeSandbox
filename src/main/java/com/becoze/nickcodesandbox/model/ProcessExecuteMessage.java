package com.becoze.nickcodesandbox.model;

import lombok.Data;

/**
 * Process Message
 */
@Data
public class ProcessExecuteMessage {
    private Integer exitCode;
    private String message;
    private String errorMessage;
    private long time;
    private long memory;
}
