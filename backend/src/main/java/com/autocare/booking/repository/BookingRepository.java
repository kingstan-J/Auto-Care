package com.autocare.booking.repository;

import com.autocare.booking.model.Booking;
import com.autocare.booking.model.BookingStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends MongoRepository<Booking, String> {

    List<Booking> findAllByCustomerIdOrderByScheduledDateDescCreatedAtDesc(String customerId);

    List<Booking> findAllByVehicleIdOrderByScheduledDateDescCreatedAtDesc(String vehicleId);

    List<Booking> findAllByOrderByScheduledDateDescCreatedAtDesc();

    List<Booking> findAllByStatusOrderByScheduledDateAscCreatedAtDesc(BookingStatus status);

    boolean existsByVehicleIdAndScheduledDateAndTimeSlotAndStatusIn(
            String vehicleId,
            LocalDate scheduledDate,
            String timeSlot,
            Collection<BookingStatus> statuses
    );

    long countByScheduledDateAndTimeSlotAndStatusIn(
            LocalDate scheduledDate,
            String timeSlot,
            Collection<BookingStatus> statuses
    );

    long countByScheduledDateAndStatusNot(LocalDate scheduledDate, BookingStatus status);

    long countByCustomerId(String customerId);
}
