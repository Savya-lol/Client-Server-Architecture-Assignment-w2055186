package com.westminster.smartcampus.error;

import java.net.URI;

import javax.ws.rs.NotAllowedException;
import javax.ws.rs.NotFoundException;
import javax.ws.rs.NotSupportedException;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {
    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(WebApplicationException exception) {
        Response response = exception.getResponse();
        int statusCode = response == null ? 500 : response.getStatus();
        String error = response == null || response.getStatusInfo() == null
            ? "Error"
            : response.getStatusInfo().getReasonPhrase();

        return ErrorResponses.build(
            statusCode,
            error,
            sanitizeMessage(exception, response),
            requestUri()
        );
    }

    private String sanitizeMessage(WebApplicationException exception, Response response) {
        if (exception instanceof NotSupportedException) {
            return "Unsupported media type. Send the payload as application/json.";
        }
        if (exception instanceof NotAllowedException) {
            return "The requested HTTP method is not allowed for this resource.";
        }
        if (exception instanceof NotFoundException) {
            return exception.getMessage() == null || exception.getMessage().trim().isEmpty()
                ? "The requested resource was not found."
                : exception.getMessage();
        }
        String message = exception.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return response == null || response.getStatusInfo() == null
                ? "The request could not be processed."
                : response.getStatusInfo().getReasonPhrase();
        }
        return message;
    }

    private URI requestUri() {
        return uriInfo == null ? null : uriInfo.getRequestUri();
    }
}

