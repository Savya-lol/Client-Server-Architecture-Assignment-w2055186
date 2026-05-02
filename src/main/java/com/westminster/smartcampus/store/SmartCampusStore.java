package com.westminster.smartcampus.store;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import javax.ws.rs.BadRequestException;
import javax.ws.rs.NotFoundException;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;

import com.westminster.smartcampus.error.LinkedResourceNotFoundException;
import com.westminster.smartcampus.error.RoomNotEmptyException;
import com.westminster.smartcampus.error.SensorUnavailableException;
import com.westminster.smartcampus.model.Room;
import com.westminster.smartcampus.model.Sensor;
import com.westminster.smartcampus.model.SensorReading;

public class SmartCampusStore {
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_MAINTENANCE = "MAINTENANCE";
    private static final String STATUS_OFFLINE = "OFFLINE";

    private final ConcurrentMap<String, Room> rooms = new ConcurrentHashMap<String, Room>();
    private final ConcurrentMap<String, Sensor> sensors = new ConcurrentHashMap<String, Sensor>();
    private final ConcurrentMap<String, List<SensorReading>> sensorReadings =
        new ConcurrentHashMap<String, List<SensorReading>>();

    public List<Room> listRooms() {
        List<Room> snapshot = new ArrayList<Room>();
        for (Room room : rooms.values()) {
            snapshot.add(copyRoom(room));
        }
        Collections.sort(snapshot, Comparator.comparing(Room::getId));
        return snapshot;
    }

    public Room getRoom(String roomId) {
        Room room = rooms.get(roomId);
        if (room == null) {
            throw new NotFoundException("Room '" + roomId + "' was not found.");
        }
        return copyRoom(room);
    }

    public synchronized Room createRoom(Room room) {
        validateRoom(room);

        String roomId = room.getId().trim();
        if (rooms.containsKey(roomId)) {
            throw new WebApplicationException(
                "Room '" + roomId + "' already exists.",
                Response.Status.CONFLICT
            );
        }

        Room stored = new Room(roomId, room.getName().trim(), room.getCapacity(), new ArrayList<String>());
        rooms.put(roomId, stored);
        return copyRoom(stored);
    }

    public synchronized boolean deleteRoom(String roomId) {
        Room room = rooms.get(roomId);
        if (room == null) {
            return false;
        }
        if (!room.getSensorIds().isEmpty()) {
            throw new RoomNotEmptyException(
                "Room '" + roomId + "' cannot be deleted because sensors are still assigned to it."
            );
        }
        rooms.remove(roomId);
        return true;
    }

    public List<Sensor> listSensors(String type) {
        List<Sensor> snapshot = new ArrayList<Sensor>();
        for (Sensor sensor : sensors.values()) {
            if (isTypeMatch(sensor, type)) {
                snapshot.add(copySensor(sensor));
            }
        }
        Collections.sort(snapshot, Comparator.comparing(Sensor::getId));
        return snapshot;
    }

    public Sensor getSensor(String sensorId) {
        Sensor sensor = sensors.get(sensorId);
        if (sensor == null) {
            throw new NotFoundException("Sensor '" + sensorId + "' was not found.");
        }
        return copySensor(sensor);
    }

    public synchronized Sensor createSensor(Sensor sensor) {
        validateSensor(sensor);

        String roomId = sensor.getRoomId().trim();
        Room room = rooms.get(roomId);
        if (room == null) {
            throw new LinkedResourceNotFoundException(
                "The roomId '" + roomId + "' does not reference an existing room."
            );
        }

        String sensorId = sensor.getId().trim();
        if (sensors.containsKey(sensorId)) {
            throw new WebApplicationException(
                "Sensor '" + sensorId + "' already exists.",
                Response.Status.CONFLICT
            );
        }

        Sensor stored = new Sensor(
            sensorId,
            sensor.getType().trim(),
            sensor.getStatus().trim().toUpperCase(),
            sensor.getCurrentValue(),
            roomId
        );

        sensors.put(sensorId, stored);
        room.getSensorIds().add(sensorId);
        sensorReadings.put(sensorId, Collections.synchronizedList(new ArrayList<SensorReading>()));

        return copySensor(stored);
    }

    public List<SensorReading> listReadings(String sensorId) {
        ensureSensorExists(sensorId);
        List<SensorReading> readings = sensorReadings.get(sensorId);
        List<SensorReading> snapshot = new ArrayList<SensorReading>();
        if (readings == null) {
            return snapshot;
        }

        synchronized (readings) {
            for (SensorReading reading : readings) {
                snapshot.add(copyReading(reading));
            }
        }

        Collections.sort(snapshot, Comparator.comparingLong(SensorReading::getTimestamp));
        return snapshot;
    }

    public SensorReading getReading(String sensorId, String readingId) {
        ensureSensorExists(sensorId);
        List<SensorReading> readings = sensorReadings.get(sensorId);
        if (readings == null) {
            throw new NotFoundException(
                "Reading '" + readingId + "' was not found for sensor '" + sensorId + "'."
            );
        }

        synchronized (readings) {
            for (SensorReading reading : readings) {
                if (reading.getId().equals(readingId)) {
                    return copyReading(reading);
                }
            }
        }

        throw new NotFoundException("Reading '" + readingId + "' was not found for sensor '" + sensorId + "'.");
    }

    public synchronized SensorReading addReading(String sensorId, SensorReading reading) {
        Sensor sensor = sensors.get(sensorId);
        if (sensor == null) {
            throw new NotFoundException("Sensor '" + sensorId + "' was not found.");
        }
        if (STATUS_MAINTENANCE.equalsIgnoreCase(sensor.getStatus())) {
            throw new SensorUnavailableException(
                "Sensor '" + sensorId + "' is in MAINTENANCE and cannot accept new readings."
            );
        }

        validateReading(reading);

        String readingId = hasText(reading.getId()) ? reading.getId().trim() : UUID.randomUUID().toString();
        long timestamp = reading.getTimestamp() > 0 ? reading.getTimestamp() : System.currentTimeMillis();

        SensorReading stored = new SensorReading(readingId, timestamp, reading.getValue());
        List<SensorReading> readings = sensorReadings.get(sensorId);
        if (readings == null) {
            readings = Collections.synchronizedList(new ArrayList<SensorReading>());
            sensorReadings.put(sensorId, readings);
        }
        readings.add(stored);
        sensor.setCurrentValue(stored.getValue());

        return copyReading(stored);
    }

    private void validateRoom(Room room) {
        if (room == null) {
            throw new BadRequestException("Room payload is required.");
        }
        requireText(room.getId(), "Room id is required.");
        requireText(room.getName(), "Room name is required.");
        if (room.getCapacity() <= 0) {
            throw new BadRequestException("Room capacity must be greater than zero.");
        }
    }

    private void validateSensor(Sensor sensor) {
        if (sensor == null) {
            throw new BadRequestException("Sensor payload is required.");
        }
        requireText(sensor.getId(), "Sensor id is required.");
        requireText(sensor.getType(), "Sensor type is required.");
        requireText(sensor.getStatus(), "Sensor status is required.");
        requireText(sensor.getRoomId(), "Sensor roomId is required.");

        String normalizedStatus = sensor.getStatus().trim().toUpperCase();
        if (!STATUS_ACTIVE.equals(normalizedStatus)
            && !STATUS_MAINTENANCE.equals(normalizedStatus)
            && !STATUS_OFFLINE.equals(normalizedStatus)) {
            throw new BadRequestException(
                "Sensor status must be one of ACTIVE, MAINTENANCE, or OFFLINE."
            );
        }
    }

    private void validateReading(SensorReading reading) {
        if (reading == null) {
            throw new BadRequestException("Sensor reading payload is required.");
        }
        if (Double.isNaN(reading.getValue()) || Double.isInfinite(reading.getValue())) {
            throw new BadRequestException("Reading value must be a valid finite number.");
        }
    }

    private boolean isTypeMatch(Sensor sensor, String type) {
        return !hasText(type) || sensor.getType().equalsIgnoreCase(type.trim());
    }

    private void ensureSensorExists(String sensorId) {
        if (!sensors.containsKey(sensorId)) {
            throw new NotFoundException("Sensor '" + sensorId + "' was not found.");
        }
    }

    private void requireText(String value, String message) {
        if (!hasText(value)) {
            throw new BadRequestException(message);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private Room copyRoom(Room room) {
        return new Room(room.getId(), room.getName(), room.getCapacity(), room.getSensorIds());
    }

    private Sensor copySensor(Sensor sensor) {
        return new Sensor(
            sensor.getId(),
            sensor.getType(),
            sensor.getStatus(),
            sensor.getCurrentValue(),
            sensor.getRoomId()
        );
    }

    private SensorReading copyReading(SensorReading reading) {
        return new SensorReading(reading.getId(), reading.getTimestamp(), reading.getValue());
    }
}

