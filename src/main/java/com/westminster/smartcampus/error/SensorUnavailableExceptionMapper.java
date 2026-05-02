package com.westminster.smartcampus.error;

import java.net.URI;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

@Provider
public class SensorUnavailableExceptionMapper implements ExceptionMapper<SensorUnavailableException> {
    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(SensorUnavailableException exception) {
        return ErrorResponses.build(
            Response.Status.FORBIDDEN.getStatusCode(),
            "Forbidden",
            exception.getMessage(),
            requestUri()
        );
    }

    private URI requestUri() {
        return uriInfo == null ? null : uriInfo.getRequestUri();
    }
}

