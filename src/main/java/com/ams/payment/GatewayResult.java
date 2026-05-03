package com.ams.payment;

public record GatewayResult(boolean success, String id, String message, String rawJson) {
    public static GatewayResult ok(String id, String message) { return new GatewayResult(true, id, message, null); }
    public static GatewayResult fail(String message) { return new GatewayResult(false, null, message, null); }
}
