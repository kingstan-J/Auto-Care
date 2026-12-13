package com.autocare.vehicle.service;

import com.autocare.booking.model.BookingStatus;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.autocare.vehicle.dto.VehicleRequest;
import com.autocare.vehicle.dto.VehicleResponse;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.repository.VehicleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class VehicleService {

    private static final Set<BookingStatus> BLOCKING_BOOKING_STATUSES = EnumSet.of(
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED,
            BookingStatus.VEHICLE_RECEIVED,
            BookingStatus.IN_PROGRESS,
            BookingStatus.READY_FOR_DELIVERY
    );

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final JobCardRepository jobCardRepository;

    public VehicleService(
            VehicleRepository vehicleRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository,
            JobCardRepository jobCardRepository
    ) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.jobCardRepository = jobCardRepository;
    }

    public List<VehicleResponse> listCustomerVehicles(String customerId) {
        return vehicleRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(VehicleResponse::from)
                .toList();
    }

    public Vehicle getById(String vehicleId) {
        return vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
    }

    public Vehicle getOwnedVehicle(String vehicleId, String customerId) {
        Vehicle vehicle = getById(vehicleId);
        if (!vehicle.getCustomerId().equals(customerId)) {
            throw new BusinessException("You do not have permission to access this vehicle", HttpStatus.FORBIDDEN);
        }
        return vehicle;
    }

    public VehicleResponse createVehicleForCustomer(String customerId, VehicleRequest request) {
        User customerUser = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));
        if (customerUser.getRole() != Role.CUSTOMER) {
            throw new BusinessException("Vehicles can only belong to customer accounts", HttpStatus.BAD_REQUEST);
        }

        String reg = request.registrationNumber().trim().toUpperCase(Locale.ROOT);
        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(reg)) {
            throw new BusinessException("A vehicle with registration number " + reg + " is already registered", HttpStatus.CONFLICT);
        }

        Vehicle vehicle = new Vehicle();
        vehicle.setCustomerId(customerId);
        applyFields(vehicle, request, reg);
        return VehicleResponse.from(vehicleRepository.save(vehicle));
    }

    public VehicleResponse updateVehicle(String vehicleId, String actingCustomerId, boolean isAdmin, VehicleRequest request) {
        Vehicle vehicle = isAdmin ? getById(vehicleId) : getOwnedVehicle(vehicleId, actingCustomerId);
        String reg = request.registrationNumber().trim().toUpperCase(Locale.ROOT);

        if (!vehicle.getRegistrationNumber().equalsIgnoreCase(reg)
                && vehicleRepository.existsByRegistrationNumberIgnoreCase(reg)) {
            throw new BusinessException("Another vehicle already uses registration number " + reg, HttpStatus.CONFLICT);
        }

        applyFields(vehicle, request, reg);
        return VehicleResponse.from(vehicleRepository.save(vehicle));
    }

    public void deleteCustomerVehicle(String vehicleId, String customerId) {
        Vehicle vehicle = getOwnedVehicle(vehicleId, customerId);

        boolean hasActiveBooking = bookingRepository.findAllByVehicleIdOrderByScheduledDateDescCreatedAtDesc(vehicleId)
                .stream()
                .anyMatch(b -> BLOCKING_BOOKING_STATUSES.contains(b.getStatus()));
        if (hasActiveBooking) {
            throw new BusinessException(
                    "Cannot delete a vehicle with active workshop appointments",
                    HttpStatus.CONFLICT
            );
        }

        boolean hasOpenJobCard = jobCardRepository.findAllByVehicleIdOrderByCreatedAtDesc(vehicleId)
                .stream()
                .anyMatch(j -> j.getStatus() != JobCardStatus.COMPLETED);
        if (hasOpenJobCard) {
            throw new BusinessException(
                    "Cannot delete a vehicle with an open workshop job card",
                    HttpStatus.CONFLICT
            );
        }

        vehicleRepository.delete(vehicle);
    }

    private void applyFields(Vehicle vehicle, VehicleRequest request, String normalizedReg) {
        vehicle.setBrand(request.brand().trim());
        vehicle.setModel(request.model().trim());
        vehicle.setManufacturingYear(request.manufacturingYear());
        vehicle.setRegistrationNumber(normalizedReg);
        vehicle.setFuelType(request.fuelType().trim());
        vehicle.setTransmissionType(request.transmissionType().trim());
        vehicle.setKilometresDriven(request.kilometresDriven());
        vehicle.setColor(trimToNull(request.color()));
        vehicle.setNotes(trimToNull(request.notes()));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
