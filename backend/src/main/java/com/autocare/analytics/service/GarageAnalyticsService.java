package com.autocare.analytics.service;

import com.autocare.analytics.dto.GarageAnalyticsResponse;
import com.autocare.assignment.model.WorkAssignment;
import com.autocare.assignment.model.WorkAssignmentStatus;
import com.autocare.assignment.repository.WorkAssignmentRepository;
import com.autocare.booking.model.BookedServiceItem;
import com.autocare.booking.model.Booking;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.inspection.model.InspectionStatus;
import com.autocare.inspection.model.VehicleInspection;
import com.autocare.inspection.repository.VehicleInspectionRepository;
import com.autocare.invoice.model.Invoice;
import com.autocare.invoice.model.InvoicePaymentStatus;
import com.autocare.invoice.repository.InvoiceRepository;
import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.mechanic.model.MechanicProfile;
import com.autocare.mechanic.repository.MechanicProfileRepository;
import com.autocare.order.model.Order;
import com.autocare.order.model.OrderItemSnapshot;
import com.autocare.order.model.OrderStatus;
import com.autocare.order.repository.OrderRepository;
import com.autocare.product.model.Product;
import com.autocare.product.repository.ProductRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GarageAnalyticsService {

    private static final int LOW_STOCK_THRESHOLD = 5;

    private final BookingRepository bookingRepository;
    private final JobCardRepository jobCardRepository;
    private final InvoiceRepository invoiceRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final WorkAssignmentRepository assignmentRepository;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final VehicleInspectionRepository inspectionRepository;

    public GarageAnalyticsService(
            BookingRepository bookingRepository,
            JobCardRepository jobCardRepository,
            InvoiceRepository invoiceRepository,
            OrderRepository orderRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            WorkAssignmentRepository assignmentRepository,
            MechanicProfileRepository mechanicProfileRepository,
            VehicleInspectionRepository inspectionRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.jobCardRepository = jobCardRepository;
        this.invoiceRepository = invoiceRepository;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.inspectionRepository = inspectionRepository;
    }

    public GarageAnalyticsResponse buildLiveAnalytics() {
        List<Booking> bookings = bookingRepository.findAll();
        List<JobCard> jobCards = jobCardRepository.findAll();
        List<Invoice> invoices = invoiceRepository.findAll();
        List<Order> orders = orderRepository.findAll();
        List<Product> products = productRepository.findAll();
        List<User> customers = userRepository.findAllByRoleOrderByCreatedAtDesc(Role.CUSTOMER);
        List<WorkAssignment> assignments = assignmentRepository.findAll();
        List<MechanicProfile> mechanics = mechanicProfileRepository.findAll();
        List<VehicleInspection> inspections = inspectionRepository.findAll();

        // 1. Monthly Revenue (last 6 months from real PAID invoices + PAID non-refunded orders)
        YearMonth currentMonth = YearMonth.now(ZoneOffset.UTC);
        Map<YearMonth, BigDecimal> serviceRevMap = new LinkedHashMap<>();
        Map<YearMonth, BigDecimal> partsRevMap = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth m = currentMonth.minusMonths(i);
            serviceRevMap.put(m, BigDecimal.ZERO);
            partsRevMap.put(m, BigDecimal.ZERO);
        }

        for (Invoice inv : invoices) {
            if (inv.getPaymentStatus() == InvoicePaymentStatus.PAID && inv.getFinalAmount() != null) {
                Instant ts = inv.getPaidAt() != null ? inv.getPaidAt() : inv.getIssuedAt();
                if (ts != null) {
                    YearMonth ym = YearMonth.from(ts.atZone(ZoneOffset.UTC));
                    if (serviceRevMap.containsKey(ym)) {
                        serviceRevMap.put(ym, serviceRevMap.get(ym).add(inv.getFinalAmount()));
                    }
                }
            }
        }
        for (Order ord : orders) {
            if ("PAID".equals(ord.getPaymentStatus())
                    && ord.getStatus() != OrderStatus.REFUNDED
                    && ord.getStatus() != OrderStatus.CANCELLED
                    && ord.getTotalAmount() != null) {
                Instant ts = ord.getCreatedAt();
                if (ts != null) {
                    YearMonth ym = YearMonth.from(ts.atZone(ZoneOffset.UTC));
                    if (partsRevMap.containsKey(ym)) {
                        partsRevMap.put(ym, partsRevMap.get(ym).add(ord.getTotalAmount()));
                    }
                }
            }
        }
        List<GarageAnalyticsResponse.MonthlyRevenuePoint> monthlyRevenue = serviceRevMap.keySet().stream()
                .map(ym -> {
                    BigDecimal s = serviceRevMap.get(ym);
                    BigDecimal p = partsRevMap.get(ym);
                    return new GarageAnalyticsResponse.MonthlyRevenuePoint(ym.toString(), s, p, s.add(p));
                })
                .toList();

        // 2. Daily Bookings (last 14 days from bookings.scheduledDate)
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Map<LocalDate, Long> dailyMap = new LinkedHashMap<>();
        for (int i = 13; i >= 0; i--) {
            dailyMap.put(today.minusDays(i), 0L);
        }
        for (Booking b : bookings) {
            if (b.getScheduledDate() != null && dailyMap.containsKey(b.getScheduledDate())) {
                dailyMap.put(b.getScheduledDate(), dailyMap.get(b.getScheduledDate()) + 1);
            }
        }
        List<GarageAnalyticsResponse.DailyBookingPoint> dailyBookings = dailyMap.entrySet().stream()
                .map(e -> new GarageAnalyticsResponse.DailyBookingPoint(e.getKey().toString(), e.getValue()))
                .toList();

        // 3. Completed / Pending / In-Progress Jobs
        long completedJobs = jobCards.stream()
                .filter(j -> j.getStatus() == JobCardStatus.COMPLETED || j.getStatus() == JobCardStatus.READY_FOR_DELIVERY)
                .count();
        long pendingJobs = jobCards.stream()
                .filter(j -> j.getStatus() == JobCardStatus.OPEN || j.getStatus() == JobCardStatus.ON_HOLD)
                .count();
        long inProgressJobs = jobCards.stream()
                .filter(j -> j.getStatus() == JobCardStatus.IN_PROGRESS)
                .count();

        // 4. Popular Services
        Map<String, long[]> svcCount = new HashMap<>();
        Map<String, BigDecimal> svcValue = new HashMap<>();
        for (Booking b : bookings) {
            if (b.getServices() == null) continue;
            for (BookedServiceItem item : b.getServices()) {
                String name = item.getServiceName() != null ? item.getServiceName() : "Workshop Service";
                svcCount.computeIfAbsent(name, k -> new long[1])[0]++;
                svcValue.put(name, svcValue.getOrDefault(name, BigDecimal.ZERO)
                        .add(item.getBasePrice() != null ? item.getBasePrice() : BigDecimal.ZERO));
            }
        }
        List<GarageAnalyticsResponse.PopularServiceMetric> popularServices = svcCount.entrySet().stream()
                .map(e -> new GarageAnalyticsResponse.PopularServiceMetric(
                        e.getKey(),
                        e.getValue()[0],
                        svcValue.getOrDefault(e.getKey(), BigDecimal.ZERO)
                ))
                .sorted(Comparator.comparingLong(GarageAnalyticsResponse.PopularServiceMetric::bookingCount).reversed())
                .limit(8)
                .toList();

        // 5. Mechanic Workload
        Map<String, String> mechNames = new HashMap<>();
        for (User u : userRepository.findAllByRoleOrderByCreatedAtDesc(Role.MECHANIC)) {
            mechNames.put(u.getId(), u.getFullName());
        }
        List<GarageAnalyticsResponse.MechanicWorkloadMetric> mechanicWorkload = mechanics.stream()
                .map(mp -> {
                    List<WorkAssignment> mine = assignments.stream()
                            .filter(a -> mp.getUserId().equals(a.getMechanicId()))
                            .toList();
                    long active = mine.stream()
                            .filter(a -> a.getStatus() == WorkAssignmentStatus.ASSIGNED
                                    || a.getStatus() == WorkAssignmentStatus.ACCEPTED
                                    || a.getStatus() == WorkAssignmentStatus.IN_PROGRESS
                                    || a.getStatus() == WorkAssignmentStatus.ON_HOLD)
                            .count();
                    long done = mine.stream()
                            .filter(a -> a.getStatus() == WorkAssignmentStatus.COMPLETED)
                            .count();
                    return new GarageAnalyticsResponse.MechanicWorkloadMetric(
                            mp.getUserId(),
                            mechNames.getOrDefault(mp.getUserId(), mp.getEmployeeCode()),
                            mp.isAvailable(),
                            active,
                            done,
                            mine.size()
                    );
                })
                .sorted(Comparator.comparingLong(GarageAnalyticsResponse.MechanicWorkloadMetric::activeTasks).reversed())
                .toList();

        // 6. Spare Parts Sales & Top Products
        long paidOrders = orders.stream()
                .filter(o -> "PAID".equals(o.getPaymentStatus()) && o.getStatus() != OrderStatus.REFUNDED)
                .count();
        long deliveredOrders = orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
                .count();
        BigDecimal totalPartsRevenue = orders.stream()
                .filter(o -> "PAID".equals(o.getPaymentStatus())
                        && o.getStatus() != OrderStatus.REFUNDED
                        && o.getStatus() != OrderStatus.CANCELLED
                        && o.getTotalAmount() != null)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, String> prodNames = new HashMap<>();
        Map<String, long[]> prodUnits = new HashMap<>();
        Map<String, BigDecimal> prodRev = new HashMap<>();
        for (Order ord : orders) {
            if (ord.getStatus() == OrderStatus.CANCELLED || ord.getStatus() == OrderStatus.REFUNDED) continue;
            if (ord.getItems() == null) continue;
            for (OrderItemSnapshot snap : ord.getItems()) {
                String pid = snap.getProductId();
                prodNames.put(pid, snap.getProductName());
                prodUnits.computeIfAbsent(pid, k -> new long[1])[0] += snap.getQuantity();
                prodRev.put(pid, prodRev.getOrDefault(pid, BigDecimal.ZERO)
                        .add(snap.getLineTotal() != null ? snap.getLineTotal() : BigDecimal.ZERO));
            }
        }
        List<GarageAnalyticsResponse.TopProductMetric> topProducts = prodUnits.entrySet().stream()
                .map(e -> new GarageAnalyticsResponse.TopProductMetric(
                        e.getKey(),
                        prodNames.getOrDefault(e.getKey(), "Spare Part"),
                        e.getValue()[0],
                        prodRev.getOrDefault(e.getKey(), BigDecimal.ZERO)
                ))
                .sorted(Comparator.comparingLong(GarageAnalyticsResponse.TopProductMetric::unitsSold).reversed())
                .limit(5)
                .toList();

        GarageAnalyticsResponse.SparePartsSalesSummary sparePartsSales = new GarageAnalyticsResponse.SparePartsSalesSummary(
                orders.size(),
                paidOrders,
                deliveredOrders,
                totalPartsRevenue,
                topProducts
        );

        // 7. Real Product Stock Alerts
        List<GarageAnalyticsResponse.StockAlertItem> stockAlerts = products.stream()
                .filter(Product::isActive)
                .filter(p -> p.getStockQuantity() <= LOW_STOCK_THRESHOLD)
                .sorted(Comparator.comparingInt(Product::getStockQuantity))
                .map(p -> new GarageAnalyticsResponse.StockAlertItem(
                        p.getId(),
                        p.getSku(),
                        p.getName(),
                        p.getStockQuantity(),
                        p.getStockQuantity() == 0 ? "OUT_OF_STOCK" : "LOW_STOCK"
                ))
                .toList();

        // 8. Customer Growth (last 6 months from users.createdAt)
        Map<YearMonth, Long> custGrowthMap = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            custGrowthMap.put(currentMonth.minusMonths(i), 0L);
        }
        for (User c : customers) {
            if (c.getCreatedAt() != null) {
                YearMonth ym = YearMonth.from(c.getCreatedAt().atZone(ZoneOffset.UTC));
                if (custGrowthMap.containsKey(ym)) {
                    custGrowthMap.put(ym, custGrowthMap.get(ym) + 1);
                }
            }
        }
        List<GarageAnalyticsResponse.CustomerGrowthPoint> customerGrowth = custGrowthMap.entrySet().stream()
                .map(e -> new GarageAnalyticsResponse.CustomerGrowthPoint(e.getKey().toString(), e.getValue()))
                .toList();

        // 9. Used-Car Inspection Statistics
        Map<String, Long> inspectionStats = new LinkedHashMap<>();
        for (InspectionStatus st : InspectionStatus.values()) {
            long cnt = inspections.stream().filter(i -> i.getStatus() == st).count();
            inspectionStats.put(st.name(), cnt);
        }

        return new GarageAnalyticsResponse(
                "Aggregated directly from live MongoDB collections (bookings, jobCards, invoices, orders, products, users, workAssignments, mechanicProfiles, vehicleInspections).",
                monthlyRevenue,
                dailyBookings,
                completedJobs,
                pendingJobs,
                inProgressJobs,
                popularServices,
                mechanicWorkload,
                sparePartsSales,
                stockAlerts,
                customerGrowth,
                customers.size(),
                inspectionStats
        );
    }
}
