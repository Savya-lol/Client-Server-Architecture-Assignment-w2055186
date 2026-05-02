package com.westminster.smartcampus.resource;

import java.util.List;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import com.westminster.smartcampus.model.SensorReading;
import com.westminster.smartcampus.store.SmartCampusStore;

@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorReadingResource {
    private final String sensorId;
    private final SmartCampusStore store;

    public SensorReadingResource(String sensorId, SmartCampusStore store) {
        this.sensorId = sensorId;
        this.store = store;
    }

    @GET
    public List<SensorReading> listReadings() {
        return store.listReadings(sensorId);
    }

    @POST
    public Response addReading(SensorReading reading) {
        SensorReading created = store.addReading(sensorId, reading);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @GET
    @Path("{readingId}")
    public SensorReading getReading(@PathParam("readingId") String readingId) {
        return store.getReading(sensorId, readingId);
    }
}
