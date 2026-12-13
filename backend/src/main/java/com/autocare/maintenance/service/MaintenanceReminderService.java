package com.autocare.maintenance.service;

import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.maintenance.dto.MaintenanceReminderRequest;
import com.autocare.maintenance.dto.MaintenanceReminderResponse;
import com.autocare.maintenance.model.MaintenanceReminder;
import com.autocare.maintenance.model.MaintenanceType;
import com.autocare.maintenance.repository.MaintenanceReminderRepository;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.repository.VehicleRepository;
import com.autocare.vehicle.service.VehicleService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MaintenanceReminderService {

    private final MaintenanceReminderRepository reminderRepository;
    private final VehicleService vehicleService;
    private final VehicleRepository vehicleRepository;
    private final NotificationService notificationService;

    public MaintenanceReminderService(
            MaintenanceReminderRepository reminderRepository,
            VehicleService vehicleService,
            VehicleRepository vehicleRepository,
            NotificationService notificationService
    ) {
        this.reminderRepository = reminderRepository;
        this.vehicleService = vehicleService;
        this.vehicleRepository = vehicleRepository;
        this.notificationService = notificationService;
    }

    public List<MaintenanceReminderResponse> listCustomerReminders(String customerId, String vehicleId) {
        List<MaintenanceReminder> list = (vehicleId != null && !vehicleId.isBlank())
                ? reminderRepository.findAllByCustomerIdAndVehicleIdOrderByNextDueDateAsc(customerId, vehicleId)
                : reminderRepository.findAllByCustomerIdOrderByNextDueDateAsc(customerId);

        Map<String, Long> kmByVehicle = vehicleRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .collect(Collectors.toMap(Vehicle::getId, Vehicle::getKilometresDriven, (a, b) -> a));

        return list.stream()
                .map(item -> {
                    long currentKm = kmByVehicle.getOrDefault(item.getVehicleId(), item.getLastServiceOdometerKm());
                    return MaintenanceReminderResponse.from(item, currentKm);
                })
                .toList();
    }

    public MaintenanceReminderResponse createReminder(String customerId, MaintenanceReminderRequest request) {
        Vehicle vehicle = vehicleService.getOwnedVehicle(request.vehicleId(), customerId);
        MaintenanceReminder entity = new MaintenanceReminder();
        entity.setCustomerId(customerId);
        applyRequest(entity, vehicle, request);
        MaintenanceReminder saved = reminderRepository.save(entity);
        MaintenanceReminderResponse resp = MaintenanceReminderResponse.from(saved, vehicle.getKilometresDriven());
        notifyIfUrgent(saved, resp);
        return resp;
    }

    public MaintenanceReminderResponse updateReminder(String id, String customerId, MaintenanceReminderRequest request) {
        MaintenanceReminder entity = reminderRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance reminder not found"));
        Vehicle vehicle = vehicleService.getOwnedVehicle(request.vehicleId(), customerId);
        applyRequest(entity, vehicle, request);
        MaintenanceReminder saved = reminderRepository.save(entity);
        return MaintenanceReminderResponse.from(saved, vehicle.getKilometresDriven());
    }

    public MaintenanceReminderResponse markServiced(String id, String customerId, Long completedOdometerKm) {
        MaintenanceReminder entity = reminderRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance reminder not found"));
        Vehicle vehicle = vehicleService.getOwnedVehicle(entity.getVehicleId(), customerId);

        long baseKm = completedOdometerKm != null ? completedOdometerKm : vehicle.getKilometresDriven();
        if (baseKm > vehicle.getKilometresDriven()) {
            vehicle.setKilometresDriven(baseKm);
            vehicleRepository.save(vehicle);
        }
        LocalDate today = LocalDate.now();
        entity.setLastServiceOdometerKm(baseKm);
        entity.setNextDueOdometerKm(baseKm + entity.getIntervalKm());
        entity.setLastServiceDate(today);
        entity.setNextDueDate(today.plusDays(entity.getIntervalDays()));
        entity.setActive(true);
        MaintenanceReminder saved = reminderRepository.save(entity);
        return MaintenanceReminderResponse.from(saved, vehicle.getKilometresDriven());
    }

    public List<MaintenanceReminderResponse> generateDefaultsForVehicle(String customerId, String vehicleId) {
        Vehicle vehicle = vehicleService.getOwnedVehicle(vehicleId, customerId);
        Set<MaintenanceType> existingTypes = reminderRepository
                .findAllByCustomerIdAndVehicleIdOrderByNextDueDateAsc(customerId, vehicle.getId())
                .stream()
                .map(MaintenanceReminder::getType)
                .collect(Collectors.toSet());

        List<DefaultInterval> templates = List.of(
                new DefaultInterval(MaintenanceType.ENGINE_OIL_CHANGE, "Engine Oil & Filter Change", 10000, 180),
                new DefaultInterval(MaintenanceType.BRAKE_INSPECTION, "Brake Pad & Fluid Inspection", 15000, 365),
                new DefaultInterval(MaintenanceType.TYRE_ROTATION, "Tyre Rotation & Alignment Check", 8000, 180),
                new DefaultInterval(MaintenanceType.BATTERY_CHECK, "Battery Health & Terminal Check", 15000, 180),
                new DefaultInterval(MaintenanceType.AC_SERVICING, "AC Filter & Refrigerant Check", 12000, 365),
                new DefaultInterval(MaintenanceType.PERIODIC_MAINTENANCE, "Comprehensive Periodic Maintenance", 20000, 365)
        );

        List<MaintenanceReminderResponse> created = new ArrayList<>();
        LocalDate today = LocalDate.now();
        long currentKm = vehicle.getKilometresDriven();
        for (DefaultInterval tpl : templates) {
            if (existingTypes.contains(tpl.type())) {
                continue;
            }
            MaintenanceReminder rem = new MaintenanceReminder();
            rem.setCustomerId(customerId);
            rem.setVehicleId(vehicle.getId());
            rem.setVehicleSummary(vehicle.getManufacturingYear() + " " + vehicle.getBrand() + " " + vehicle.getModel());
            rem.setRegistrationNumber(vehicle.getRegistrationNumber());
            rem.setType(tpl.type());
            rem.setTitle(tpl.title());
            rem.setLastServiceOdometerKm(currentKm);
            rem.setIntervalKm(tpl.intervalKm());
            rem.setNextDueOdometerKm(currentKm + tpl.intervalKm());
            rem.setLastServiceDate(today);
            rem.setIntervalDays(tpl.intervalDays());
            rem.setNextDueDate(today.plusDays(tpl.intervalDays()));
            rem.setActive(true);
            MaintenanceReminder saved = reminderRepository.save(rem);
            created.add(MaintenanceReminderResponse.from(saved, currentKm));
        }
        return created;
    }

    public void deleteReminder(String id, String customerId) {
        MaintenanceReminder entity = reminderRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance reminder not found"));
        reminderRepository.delete(entity);
    }

    private void applyRequest(MaintenanceReminder entity, Vehicle vehicle, MaintenanceReminderRequest req) {
        long baseKm = req.lastServiceOdometerKm() != null ? req.lastServiceOdometerKm() : vehicle.getKilometresDriven();
        LocalDate baseDate = req.lastServiceDate() != null ? req.lastServiceDate() : LocalDate.now();

        entity.setVehicleId(vehicle.getId());
        entity.setVehicleSummary(vehicle.getManufacturingYear() + " " + vehicle.getBrand() + " " + vehicle.getModel());
        entity.setRegistrationNumber(vehicle.getRegistrationNumber());
        entity.setType(req.type());
        entity.setTitle(req.title() != null && !req.title().isBlank()
                ? req.title().trim()
                : req.type().name().replace('_', ' '));
        entity.setLastServiceOdometerKm(baseKm);
        entity.setIntervalKm(req.intervalKm());
        entity.setNextDueOdometerKm(baseKm + req.intervalKm());
        entity.setLastServiceDate(baseDate);
        entity.setIntervalDays(req.intervalDays());
        entity.setNextDueDate(baseDate.plusDays(req.intervalDays()));
        entity.setActive(req.active() == null || req.active());
        entity.setNotes(req.notes() != null && !req.notes().isBlank() ? req.notes().trim() : null);
    }

    private void notifyIfUrgent(MaintenanceReminder saved, MaintenanceReminderResponse resp) {
        if ("OVERDUE".equals(resp.dueStatus()) || "DUE_SOON".equals(resp.dueStatus())) {
            notificationService.notify(
                    saved.getCustomerId(),
                    NotificationType.MAINTENANCE_DUE,
                    "Maintenance " + resp.dueStatus().replace('_', ' ') + ": " + saved.getTitle(),
                    saved.getVehicleSummary() + " (" + saved.getRegistrationNumber() + ") is "
                            + resp.dueStatus().toLowerCase().replace('_', ' ')
                            + " for " + saved.getTitle() + ".",
                    "MAINT:" + saved.getId() + ":" + resp.dueStatus()
            );
        }
    }

    private record DefaultInterval(MaintenanceType type, String title, int intervalKm, int intervalDays) {
    }
}
