package com.westminster.smartcampus.api;

import javax.ws.rs.ApplicationPath;

import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

import com.westminster.smartcampus.error.LinkedResourceNotFoundExceptionMapper;
import com.westminster.smartcampus.error.JsonMappingExceptionMapper;
import com.westminster.smartcampus.error.JsonParseExceptionMapper;
import com.westminster.smartcampus.error.RoomNotEmptyExceptionMapper;
import com.westminster.smartcampus.error.SensorUnavailableExceptionMapper;
import com.westminster.smartcampus.error.ThrowableExceptionMapper;
import com.westminster.smartcampus.error.WebApplicationExceptionMapper;
import com.westminster.smartcampus.filter.ApiLoggingFilter;
import com.westminster.smartcampus.resource.DiscoveryResource;
import com.westminster.smartcampus.resource.RoomResource;
import com.westminster.smartcampus.resource.SensorResource;

@ApplicationPath("/api/v1")
public class SmartCampusApplication extends ResourceConfig {
    public SmartCampusApplication() {
        register(JacksonFeature.class);
        register(new ApplicationBinder());

        register(DiscoveryResource.class);
        register(RoomResource.class);
        register(SensorResource.class);

        register(ApiLoggingFilter.class);

        register(JsonParseExceptionMapper.class);
        register(JsonMappingExceptionMapper.class);
        register(RoomNotEmptyExceptionMapper.class);
        register(LinkedResourceNotFoundExceptionMapper.class);
        register(SensorUnavailableExceptionMapper.class);
        register(WebApplicationExceptionMapper.class);
        register(ThrowableExceptionMapper.class);
    }
}
