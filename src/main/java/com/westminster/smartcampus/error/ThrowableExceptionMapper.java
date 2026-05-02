package com.westminster.smartcampus.error;

import java.net.URI;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

@Provider
public class ThrowableExceptionMapper implements ExceptionMapper<Throwable> {
    private static final Logger LOGGER = Logger.getLogger(ThrowableExceptionMapper.class.getName());

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable exception) {
        LOGGER.log(Level.SEVERE, "Unhandled API failure", exception);
        return ErrorResponses.build(
            Response.Status.INTERNAL_SERVER_ERROR,
            "An unexpected internal error occurred.",
            requestUri()
        );
    }

    private URI requestUri() {
        return uriInfo == null ? null : uriInfo.getRequestUri();
    }
}

