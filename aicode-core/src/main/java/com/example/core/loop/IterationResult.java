package com.example.core.loop;

/**
 * 迭代结果
 */
public class IterationResult {

    private String iterationId;
    private boolean success;
    private Object data;
    private String errorMessage;

    public static IterationResult success(String iterationId, Object data) {
        IterationResult result = new IterationResult();
        result.iterationId = iterationId;
        result.success = true;
        result.data = data;
        return result;
    }

    public static IterationResult failure(String iterationId, String errorMessage) {
        IterationResult result = new IterationResult();
        result.iterationId = iterationId;
        result.success = false;
        result.errorMessage = errorMessage;
        return result;
    }

    public String getIterationId() { return iterationId; }
    public void setIterationId(String iterationId) { this.iterationId = iterationId; }
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public Object getData() { return data; }
    public void setData(Object data) { this.data = data; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
