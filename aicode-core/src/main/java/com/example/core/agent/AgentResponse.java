package com.example.core.agent;

/**
 * Agent响应
 */
public class AgentResponse {

    private String content;
    private boolean success;
    private String errorMessage;

    public static AgentResponse success(String content) {
        AgentResponse r = new AgentResponse();
        r.content = content;
        r.success = true;
        return r;
    }

    public static AgentResponse error(String errorMessage) {
        AgentResponse r = new AgentResponse();
        r.success = false;
        r.errorMessage = errorMessage;
        return r;
    }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
