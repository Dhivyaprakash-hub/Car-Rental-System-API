package com.carrentalsystem.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;

class BookingServiceTest {
    private VehicleRepository vehicles;
    private BookingRepository bookings;
    private BookingService service;
    private Vehicle vehicle;
    private LocalDate startDate;
    private Optional<Vehicle> vehicleResult;
    private boolean overlap;
    private int vehicleLookups;
    private int overlapChecks;
    private Booking savedBooking;

    @BeforeEach
    void setUp() {
        vehicle = new Vehicle("DEMO-101", "Northstar", "Comet", "SEDAN", 5, new BigDecimal("75.50"));
        startDate = LocalDate.of(2030, 6, 10);
        vehicleResult = Optional.empty();
        overlap = false;
        vehicleLookups = 0;
        overlapChecks = 0;
        savedBooking = null;

        vehicles = proxy(VehicleRepository.class, (method, args) -> {
            if (method.equals("lockById")) {
                vehicleLookups++;
                return vehicleResult;
            }
            throw new UnsupportedOperationException("Unexpected vehicle repository call: " + method);
        });
        bookings = proxy(BookingRepository.class, (method, args) -> {
            if (method.equals("hasOverlap")) {
                overlapChecks++;
                return overlap;
            }
            if (method.equals("save")) {
                savedBooking = (Booking) args[0];
                return savedBooking;
            }
            if (method.equals("findById")) {
                return Optional.empty();
            }
            throw new UnsupportedOperationException("Unexpected booking repository call: " + method);
        });
        service = new BookingService(vehicles, bookings);
    }

    @Test
    void rejectsDateRangeThatDoesNotAdvance() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(vehicle.getId(), startDate, startDate));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals(0, vehicleLookups);
        assertEquals(0, overlapChecks);
        assertNull(savedBooking);
    }

    @Test
    void calculatesTotalFromStoredRateAndRequestedDuration() {
        vehicleResult = Optional.of(vehicle);

        Booking created = service.create(vehicle.getId(), startDate, startDate.plusDays(3));

        assertEquals(new BigDecimal("75.50"), created.getDailyRate());
        assertEquals(new BigDecimal("226.50"), created.getTotalPrice());
        assertEquals(3, created.getEndDate().toEpochDay() - created.getStartDate().toEpochDay());
        assertEquals(1, vehicleLookups);
        assertEquals(1, overlapChecks);
        assertEquals(created, savedBooking);
    }

    @Test
    void rejectsOverlappingReservationWithoutSaving() {
        vehicleResult = Optional.of(vehicle);
        overlap = true;

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(vehicle.getId(), startDate, startDate.plusDays(2)));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(1, overlapChecks);
        assertNull(savedBooking);
    }

    @Test
    void returnsNotFoundForUnknownVehicle() {
        UUID unknownVehicle = UUID.randomUUID();

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(unknownVehicle, startDate, startDate.plusDays(1)));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertEquals(1, vehicleLookups);
        assertEquals(0, overlapChecks);
        assertNull(savedBooking);
    }

    private static <T> T proxy(Class<T> repositoryType, RepositoryCall call) {
        Object proxy = Proxy.newProxyInstance(repositoryType.getClassLoader(), new Class<?>[]{repositoryType},
                (instance, method, args) -> call.invoke(method.getName(), args));
        return repositoryType.cast(proxy);
    }

    @FunctionalInterface
    private interface RepositoryCall {
        Object invoke(String method, Object[] args);
    }
}
