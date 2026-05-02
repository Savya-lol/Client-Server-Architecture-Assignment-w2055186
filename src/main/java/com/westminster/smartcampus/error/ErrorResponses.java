package com.westminster.smartcampus.error;

import java.net.URI;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import com.westminster.smartcampus.model.ApiError;

public final class ErrorResponses {
    private ErrorResponses() {
    }

    public static Response build(Response.StatusType status, String message, URI requestUri) {
        return build(status.getStatusCode(), status.getReasonPhrase(), message, requestUri);
    }

    public static Response build(int status, String error, String message, URI requestUri) {
        ApiError payload = new ApiError(
            System.currentTimeMillis(),
            status,
            error,
            message,
            requestUri == null ? "" : requestUri.getPath()
        );

        return Response.status(status)
            .type(MediaType.APPLICATION_JSON)
            .entity(payload)
            .build();
    }
}

