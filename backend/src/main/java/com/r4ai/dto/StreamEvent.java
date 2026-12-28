package com.r4ai.dto;

import com.r4ai.model.PendingAction;

public record StreamEvent(
        String type,
        String delta,
        String status,
        ExecutionTrace trace,
        PendingAction pendingAction,
        String error
) {
    public static StreamEvent status(String status) {
        return new StreamEvent("status", null, status, null, null, null);
    }

    public static StreamEvent token(String delta) {
        return new StreamEvent("token", delta, null, null, null, null);
    }

    public static StreamEvent metadata(ExecutionTrace trace, PendingAction pendingAction) {
        return new StreamEvent("metadata", null, null, trace, pendingAction, null);
    }

    public static StreamEvent error(String message) {
        return new StreamEvent("error", null, null, null, null, message);
    }

    public static StreamEvent done() {
        return new StreamEvent("done", null, null, null, null, null);
    }
}
