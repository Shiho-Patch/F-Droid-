package de.storchp.fdroidbuildstatus.adapter;

public class ApiResponse<T> {

    private final T value;
    private final Status status;
    private final String errorMessage;

    public ApiResponse(T value, Status status, String errorMessage) {
        this.value = value;
        this.status = status;
        this.errorMessage = errorMessage;
    }

    public T value() {
        return value;
    }

    public Status status() {
        return status;
    }

    public String errorMessage() {
        return errorMessage;
    }

    public enum Status {
        NOT_FOUND,
        SUCCESS,
        ERROR
    }

}
