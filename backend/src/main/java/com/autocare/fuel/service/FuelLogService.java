package com.autocare.fuel.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.fuel.dto.CreateFuelLogRequest;
import com.autocare.fuel.dto.FuelLogResponse;
import com.autocare.fuel.model.FuelLog;
import com.autocare.fuel.repository.FuelLogRepository;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.repository.VehicleRepository;
import com.autocare.vehicle.service.VehicleService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class FuelLogService {

    private final FuelLogRepository fuelLogRepository;
    private final VehicleService vehicleService;
    private final VehicleRepository vehicleRepository;

    public FuelLogService(
            FuelLogRepository fuelLogRepository,
            VehicleService vehicleService,
            VehicleRepository vehicleRepository
    ) {
        this.fuelLogRepository = fuelLogRepository;
        this.vehicleService = vehicleService;
        this.vehicleRepository = vehicleRepository;
    }

    public FuelLogResponse recordFuelLog(String customerId, CreateFuelLogRequest request) {
        if (request.currentOdometerKm() <= request.previousOdometerKm()) {
            throw new BusinessException(
                    "Current odometer reading must be strictly greater than previous odometer reading",
                    HttpStatus.BAD_REQUEST
            );
        }

        Vehicle vehicle = vehicleService.getOwnedVehicle(request.vehicleId(), customerId);
        long distance = request.currentOdometerKm() - request.previousOdometerKm();
        BigDecimal qty = request.fuelQuantityLitres().setScale(2, RoundingMode.HALF_UP);
        BigDecimal price = request.fuelPricePerLitre() != null
                ? request.fuelPricePerLitre().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal expense;
        if (request.fuelExpense() != null && request.fuelExpense().compareTo(BigDecimal.ZERO) > 0) {
            expense = request.fuelExpense().setScale(2, RoundingMode.HALF_UP);
            if (price.compareTo(BigDecimal.ZERO) == 0 && qty.compareTo(BigDecimal.ZERO) > 0) {
                price = expense.divide(qty, 2, RoundingMode.HALF_UP);
            }
        } else {
            expense = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal mileage = BigDecimal.valueOf(distance).divide(qty, 2, RoundingMode.HALF_UP);
        BigDecimal expensePerKm = expense.divide(BigDecimal.valueOf(distance), 2, RoundingMode.HALF_UP);

        FuelLog log = new FuelLog();
        log.setCustomerId(customerId);
        log.setVehicleId(vehicle.getId());
        log.setVehicleSummary(vehicle.getManufacturingYear() + " " + vehicle.getBrand() + " " + vehicle.getModel());
        log.setRegistrationNumber(vehicle.getRegistrationNumber());
        log.setPreviousOdometerKm(request.previousOdometerKm());
        log.setCurrentOdometerKm(request.currentOdometerKm());
        log.setDistanceTravelledKm(distance);
        log.setFuelQuantityLitres(qty);
        log.setFuelPricePerLitre(price);
        log.setTotalFuelExpense(expense);
        log.setMileageKmPerLitre(mileage);
        log.setExpensePerKm(expensePerKm);
        log.setFuelDate(request.fuelDate() != null ? request.fuelDate() : LocalDate.now());
        log.setNotes(request.notes() != null && !request.notes().isBlank() ? request.notes().trim() : null);

        FuelLog saved = fuelLogRepository.save(log);
        if (request.currentOdometerKm() > vehicle.getKilometresDriven()) {
            vehicle.setKilometresDriven(request.currentOdometerKm());
            vehicleRepository.save(vehicle);
        }
        return FuelLogResponse.from(saved);
    }

    public FuelLogResponse.FuelHistorySummaryResponse getHistory(String customerId, String vehicleId) {
        List<FuelLog> logs = (vehicleId != null && !vehicleId.isBlank())
                ? fuelLogRepository.findAllByCustomerIdAndVehicleIdOrderByFuelDateDescCreatedAtDesc(customerId, vehicleId)
                : fuelLogRepository.findAllByCustomerIdOrderByFuelDateDescCreatedAtDesc(customerId);

        long totalDistance = logs.stream().mapToLong(FuelLog::getDistanceTravelledKm).sum();
        BigDecimal totalQty = logs.stream().map(FuelLog::getFuelQuantityLitres).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalExpense = logs.stream().map(FuelLog::getTotalFuelExpense).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal avgMileage = totalQty.compareTo(BigDecimal.ZERO) > 0
                ? BigDecimal.valueOf(totalDistance).divide(totalQty, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal avgCostPerKm = totalDistance > 0
                ? totalExpense.divide(BigDecimal.valueOf(totalDistance), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        return new FuelLogResponse.FuelHistorySummaryResponse(
                totalDistance,
                totalQty.setScale(2, RoundingMode.HALF_UP),
                totalExpense.setScale(2, RoundingMode.HALF_UP),
                avgMileage,
                avgCostPerKm,
                logs.stream().map(FuelLogResponse::from).toList()
        );
    }

    public void deleteFuelLog(String id, String customerId) {
        FuelLog log = fuelLogRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Fuel log entry not found"));
        fuelLogRepository.delete(log);
    }
}
