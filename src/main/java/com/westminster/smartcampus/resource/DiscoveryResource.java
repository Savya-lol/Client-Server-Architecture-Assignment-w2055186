package com.westminster.smartcampus.resource;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.UriInfo;

@Path("")
@Produces(MediaType.APPLICATION_JSON)
public class DiscoveryResource {
    @GET
    public Map<String, Object> discover(@Context UriInfo uriInfo) {
        String baseUri = withoutTrailingSlash(uriInfo.getBaseUri());

        Map<String, Object> contact = new LinkedHashMap<String, Object>();
        contact.put("team", "Campus Infrastructure Team");
        contact.put("email", "smartcampus@westminster.ac.uk");
        contact.put("supportHours", "Mon-Fri 09:00-17:00");

        Map<String, Object> resources = new LinkedHashMap<String, Object>();
        resources.put("rooms", baseUri + "/rooms");
        resources.put("sensors", baseUri + "/sensors");

        Map<String, Object> response = new LinkedHashMap<String, Object>();
        response.put("service", "Smart Campus Sensor & Room Management API");
        response.put("version", "v1");
        response.put("status", "online");
        response.put("contact", contact);
        response.put("resources", resources);
        return response;
    }

    private String withoutTrailingSlash(URI uri) {
        String value = uri.toString();
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}

