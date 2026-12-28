package com.r4ai.tools;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Thread-safe per-request collector passed via Spring AI ToolContext
 * to record exact tool names, arguments, and created pending actions for ExecutionTrace (Lecture 18).
 */
public class TraceCollector {

    public static final String CONTEXT_USER_ID = "userId";
    public static final String CONTEXT_TRACE_COLLECTOR = "traceCollector";

    private final List<String> toolsUsed = Collections.synchronizedList(new ArrayList<>());
    private final List<Map<String, String>> toolArguments = Collections.synchronizedList(new ArrayList<>());
    private volatile String pendingActionId;

    public void recordToolCall(String toolName, Map<String, String> args) {
        toolsUsed.add(toolName);
        toolArguments.add(args);
    }

    public void setPendingActionId(String pendingActionId) {
        this.pendingActionId = pendingActionId;
    }

    public List<String> getToolsUsed() {
        return List.copyOf(toolsUsed);
    }

    public List<Map<String, String>> getToolArguments() {
        return List.copyOf(toolArguments);
    }

    public String getPendingActionId() {
        return pendingActionId;
    }
}
