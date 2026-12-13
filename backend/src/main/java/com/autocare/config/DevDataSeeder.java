package com.autocare.config;

import com.autocare.customer.service.CustomerService;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.knowledge.model.ArticleCategory;
import com.autocare.knowledge.model.KnowledgeArticle;
import com.autocare.knowledge.model.ModerationStatus;
import com.autocare.knowledge.repository.KnowledgeArticleRepository;
import com.autocare.loyalty.service.LoyaltyService;
import com.autocare.mechanic.model.MechanicProfile;
import com.autocare.mechanic.repository.MechanicProfileRepository;
import com.autocare.product.model.Product;
import com.autocare.product.model.ProductCategory;
import com.autocare.product.model.StockMovement;
import com.autocare.product.model.StockMovementReason;
import com.autocare.product.model.VehicleFitment;
import com.autocare.product.repository.ProductRepository;
import com.autocare.product.repository.StockMovementRepository;
import com.autocare.service.model.WorkshopService;
import com.autocare.service.repository.WorkshopServiceRepository;
import com.autocare.usedcar.model.UsedCarListing;
import com.autocare.usedcar.model.UsedCarListingStatus;
import com.autocare.usedcar.repository.UsedCarListingRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final CustomerService customerService;
    private final ServiceDepartmentRepository departmentRepository;
    private final WorkshopServiceRepository serviceRepository;
    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UsedCarListingRepository usedCarListingRepository;
    private final KnowledgeArticleRepository knowledgeArticleRepository;
    private final LoyaltyService loyaltyService;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public DevDataSeeder(
            UserRepository userRepository,
            MechanicProfileRepository mechanicProfileRepository,
            CustomerService customerService,
            ServiceDepartmentRepository departmentRepository,
            WorkshopServiceRepository serviceRepository,
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            UsedCarListingRepository usedCarListingRepository,
            KnowledgeArticleRepository knowledgeArticleRepository,
            LoyaltyService loyaltyService,
            PasswordEncoder passwordEncoder,
            Environment environment
    ) {
        this.userRepository = userRepository;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.customerService = customerService;
        this.departmentRepository = departmentRepository;
        this.serviceRepository = serviceRepository;
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.usedCarListingRepository = usedCarListingRepository;
        this.knowledgeArticleRepository = knowledgeArticleRepository;
        this.loyaltyService = loyaltyService;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    public void run(String... args) {
        if (Arrays.asList(environment.getActiveProfiles()).contains("prod")) {
            log.warn("Production profile detected; skipping DevDataSeeder.");
            return;
        }

        seedDepartmentsAndServices();
        seedWorkshopProducts();

        seedUser(
                "AutoCare Workshop Admin",
                "admin@autocare.local",
                "+1 555 010 0001",
                environment.getProperty("DEV_ADMIN_PASSWORD", "AutoCareAdmin#2026"),
                Role.ADMIN
        );

        String mechPassword = environment.getProperty("DEV_MECHANIC_PASSWORD", "AutoCareMech#2026");

        seedMechanic(
                "Marcus Vance",
                "mechanic@autocare.local",
                "+1 555 010 0002",
                mechPassword,
                "MECH-001",
                "Mechanical and Internal Repairs",
                List.of("Engine Diagnostics", "Powertrain", "Brake & Oil Service"),
                8,
                "8 years specializing in engine overhauls, timing systems, and OBD-II diagnostics.",
                List.of("ASE Master Technician", "Hybrid High-Voltage Certified")
        );

        seedMechanic(
                "Sofia Navarro",
                "mechanic2@autocare.local",
                "+1 555 010 0004",
                mechPassword,
                "MECH-002",
                "Car Washing and Detailing",
                List.of("Ceramic Coating", "Interior Detailing", "Paint Correction"),
                5,
                "5 years in precision multi-stage polishing and interior steam restoration.",
                List.of("IDA Certified Detailer")
        );

        seedMechanic(
                "Devon Brooks",
                "mechanic3@autocare.local",
                "+1 555 010 0005",
                mechPassword,
                "MECH-003",
                "Wheel and Tyre Alignment",
                List.of("3D Laser Wheel Alignment", "Suspension Geometry", "Road-Force Balancing"),
                6,
                "6 years in 4-wheel alignment, camber/caster correction, and ADAS steering reset.",
                List.of("Hunter Alignment Specialist")
        );

        User customer = seedUser(
                "Elena Brooks",
                "customer@autocare.local",
                "+1 555 010 0003",
                environment.getProperty("DEV_CUSTOMER_PASSWORD", "AutoCareCust#2026"),
                Role.CUSTOMER
        );
        if (customer != null) {
            customerService.createProfileForUser(customer.getId(), "120 Oakridge Ave", "Springfield");
            loyaltyService.getOrCreateAccount(customer.getId());
            seedSampleUsedCars(customer);
        }
        seedKnowledgeArticles(customer);

        log.info("Local development departments, services, and sample accounts verified (dev profile active).");
    }

    private void seedWorkshopProducts() {
        if (productRepository.count() > 0) {
            return;
        }
        createPart("AC-BRK-101", "Ceramic Front Brake Pad Set", ProductCategory.BRAKE_PARTS,
                "OEM-grade low-dust ceramic brake pads with stainless abutment hardware.", "3499.00", 24,
                List.of(
                        new VehicleFitment("Hyundai", "i20", 2018, 2025, "Petrol"),
                        new VehicleFitment("Hyundai", "i20", 2018, 2023, "Diesel"),
                        new VehicleFitment("Honda", "Civic", 2016, 2024, "Petrol")
                ));
        createPart("AC-ENG-104", "Full Synthetic 5W-30 Oil & Filter Kit", ProductCategory.ENGINE_PARTS,
                "API SP full synthetic engine oil paired with pleated OEM oil cartridge filter.", "2899.00", 30,
                List.of(
                        new VehicleFitment("Toyota", "Camry", 2018, 2025, "Petrol"),
                        new VehicleFitment("Toyota", "Camry", 2018, 2025, "Hybrid"),
                        new VehicleFitment("Honda", "Civic", 2016, 2025, "Petrol")
                ));
        createPart("AC-ELC-202", "Laser Iridium Spark Plug Set (Pack of 4)", ProductCategory.ELECTRICAL_PARTS,
                "Fine-wire iridium center electrodes for crisp cold starts and stable idle.", "2499.00", 20,
                List.of(
                        new VehicleFitment("Honda", "Civic", 2017, 2025, "Petrol"),
                        new VehicleFitment("Hyundai", "i20", 2020, 2025, "Petrol")
                ));
        createPart("AC-SUS-301", "Twin-Tube Gas Front Strut Absorber", ProductCategory.SUSPENSION_PARTS,
                "Nitrogen-charged damper calibrated for OEM ride comfort and corner stability.", "6499.00", 12,
                List.of(
                        new VehicleFitment("Toyota", "RAV4", 2019, 2025, "Hybrid"),
                        new VehicleFitment("Toyota", "RAV4", 2019, 2025, "Petrol")
                ));
        createPart("AC-BDY-401", "OE Primered Front Fender Assembly", ProductCategory.BODY_PARTS,
                "Laser-stamped heavy-gauge galvanized steel fender ready for paint booth.", "9500.00", 6,
                List.of(
                        new VehicleFitment("Mazda", "Mazda 3", 2019, 2024, "Petrol")
                ));
        createPart("AC-INT-501", "All-Weather Laser-Measured Floor Mat Set", ProductCategory.INTERIOR_ACCESSORIES,
                "Odorless TPE custom-contoured cabin mats with anti-slip anchor clips.", "3299.00", 18,
                List.of(
                        new VehicleFitment("Honda", "Civic", 2022, 2025, "Any")
                ));
        createPart("AC-EXT-601", "Aerodynamic Beam Wiper Blade Pair", ProductCategory.EXTERIOR_ACCESSORIES,
                "Graphite-coated rubber dual beam blades for streak-free rain clearing.", "1299.00", 35,
                List.of(
                        new VehicleFitment("Hyundai", "i20", 2015, 2025, "Any"),
                        new VehicleFitment("Toyota", "Camry", 2018, 2025, "Any")
                ));
        createPart("AC-CAR-701", "SiO2 Ceramic Gloss Wash & Sealant Kit", ProductCategory.CAR_CARE_PRODUCTS,
                "pH-neutral snow foam wash plus SiO2 hydrophobic gloss spray sealant.", "1799.00", 28,
                List.of());
        createPart("AC-BAT-801", "EFB 12V 65Ah Start-Stop Workshop Battery", ProductCategory.BATTERIES,
                "Enhanced flooded battery built for stop-start vehicles and AC electrical load.", "6899.00", 10,
                List.of(
                        new VehicleFitment("Hyundai", "i20", 2019, 2025, "Petrol"),
                        new VehicleFitment("Toyota", "Camry", 2018, 2025, "Petrol")
                ));
        createPart("AC-TYR-901", "All-Season Touring Radial Tyre 205/55R16", ProductCategory.TYRES,
                "Silica-compound touring radial with wet braking sipes and low road noise.", "5499.00", 16,
                List.of(
                        new VehicleFitment("Honda", "Civic", 2016, 2024, "Any"),
                        new VehicleFitment("Mazda", "Mazda 3", 2019, 2024, "Any")
                ));
    }

    private void createPart(
            String sku,
            String name,
            ProductCategory category,
            String summary,
            String price,
            int stock,
            List<VehicleFitment> fitments
    ) {
        Product p = new Product();
        p.setSku(sku);
        p.setName(name);
        p.setCategory(category);
        p.setBrand("AutoCare Workshop OEM");
        p.setSummary(summary);
        p.setDescription(summary + " Backed directly by AutoCare Workshop parts counter warranty.");
        p.setPrice(new BigDecimal(price));
        p.setStockQuantity(stock);
        p.setActive(true);
        p.setUniversalFit(fitments.isEmpty());
        p.setCompatibleVehicles(fitments);
        p.setSoldByWorkshop(true);
        Product saved = productRepository.save(p);

        StockMovement m = new StockMovement();
        m.setProductId(saved.getId());
        m.setSku(saved.getSku());
        m.setProductName(saved.getName());
        m.setChangeQuantity(stock);
        m.setPreviousStock(0);
        m.setNewStock(stock);
        m.setReason(StockMovementReason.INITIAL_STOCK);
        m.setNotes("Seeded workshop opening inventory");
        stockMovementRepository.save(m);
    }

    private void seedSampleUsedCars(User seller) {
        if (usedCarListingRepository.count() > 0) {
            return;
        }
        UsedCarListing c1 = new UsedCarListing();
        c1.setListingCode("UC-SEED-1001");
        c1.setSellerId(seller.getId());
        c1.setSellerName(seller.getFullName());
        c1.setSellerCity("Springfield");
        c1.setWorkshopOwned(false);
        c1.setTitle("2021 Honda Civic Touring Sedan");
        c1.setBrand("Honda");
        c1.setModel("Civic");
        c1.setVariant("Touring 1.5T");
        c1.setManufacturingYear(2021);
        c1.setKilometresDriven(38200);
        c1.setFuelType("Petrol");
        c1.setTransmission("CVT Automatic");
        c1.setOwnershipCount(1);
        c1.setExpectedPrice(new BigDecimal("1150000.00"));
        c1.setLocation("Springfield");
        c1.setInsuranceDetails("Comprehensive Insurance valid through Dec 2027");
        c1.setRegistrationDetails("SP-09-XC-4421");
        c1.setColor("Midnight Navy");
        c1.setDescription("Single-owner sedan kept garaged with regular scheduled maintenance logs. Open to AutoCare workshop pre-purchase inspection.");
        c1.setStatus(UsedCarListingStatus.ACTIVE);
        usedCarListingRepository.save(c1);

        UsedCarListing c2 = new UsedCarListing();
        c2.setListingCode("UC-SEED-1002");
        c2.setSellerId(seller.getId());
        c2.setSellerName(seller.getFullName());
        c2.setSellerCity("Springfield");
        c2.setWorkshopOwned(false);
        c2.setTitle("2020 Toyota RAV4 XLE Hybrid AWD");
        c2.setBrand("Toyota");
        c2.setModel("RAV4");
        c2.setVariant("XLE Hybrid AWD");
        c2.setManufacturingYear(2020);
        c2.setKilometresDriven(51400);
        c2.setFuelType("Hybrid");
        c2.setTransmission("Automatic");
        c2.setOwnershipCount(1);
        c2.setExpectedPrice(new BigDecimal("1890000.00"));
        c2.setLocation("Springfield");
        c2.setInsuranceDetails("Zero-Depreciation Policy active");
        c2.setRegistrationDetails("SP-14-HY-9910");
        c2.setColor("Graphite Slate");
        c2.setDescription("All-wheel-drive hybrid SUV with smooth eCVT drivetrain, clean cabin, and highway miles.");
        c2.setStatus(UsedCarListingStatus.ACTIVE);
        usedCarListingRepository.save(c2);
    }

    private void seedDepartmentsAndServices() {
        if (departmentRepository.count() > 0) {
            return;
        }

        ServiceDepartment d1 = createDept("Mechanical and Internal Repairs",
                "Engine diagnostics, oil services, brakes, clutch, and internal powertrain repairs.", 1);
        ServiceDepartment d2 = createDept("Car Washing and Detailing",
                "Snow foam exterior wash, deep interior steam cleaning, polishing, and ceramic care.", 2);
        ServiceDepartment d3 = createDept("Welding and Fabrication",
                "TIG/MIG exhaust repair, structural underbody patching, and custom bracket fabrication.", 3);
        ServiceDepartment d4 = createDept("Car Painting",
                "Digital color matching, spray booth panel refinishing, and clear-coat restoration.", 4);
        ServiceDepartment d5 = createDept("Car Body Alignment",
                "Laser unibody frame geometry correction and door/fender panel gap alignment.", 5);
        ServiceDepartment d6 = createDept("Wheel and Tyre Alignment",
                "3D four-wheel laser alignment, road-force balancing, and tyre service.", 6);
        ServiceDepartment d7 = createDept("Electrical and AC Services",
                "AC refrigerant recharge, compressor repair, battery/alternator diagnostics, and wiring.", 7);

        createService(d1, "Engine Oil Change & Filter Service",
                "Full synthetic oil drain, OEM filter replacement, and fluid level check.", "2999.00", 60);
        createService(d1, "Brake Pad & Rotor Overhaul",
                "Front/rear brake inspection, pad replacement, and rotor resurfacing.", "4499.00", 120);
        createService(d2, "Full Exterior Wash & Interior Detailing",
                "pH-neutral foam wash, clay decontamination, and interior steam sanitization.", "1999.00", 90);
        createService(d3, "Stainless Exhaust TIG Welding",
                "Leak repair, muffler seam welding, and flange fabrication.", "3200.00", 90);
        createService(d4, "Single Panel Booth Paint & Blend",
                "Spectrophotometer tint matching and baked clear-coat finish.", "9500.00", 360);
        createService(d5, "Laser Chassis & Body Gap Alignment",
                "Unibody reference verification and panel gap calibration.", "5800.00", 180);
        createService(d6, "4-Wheel 3D Laser Wheel Alignment",
                "Precision camber, caster, toe calibration, and steering angle reset.", "1499.00", 60);
        createService(d7, "AC Diagnostics & Refrigerant Recharge",
                "Vacuum leak check, UV dye test, and AC refrigerant refill.", "2299.00", 75);
    }

    private ServiceDepartment createDept(String name, String description, int order) {
        ServiceDepartment dept = new ServiceDepartment();
        dept.setName(name);
        dept.setSlug(toSlug(name));
        dept.setDescription(description);
        dept.setDisplayOrder(order);
        dept.setActive(true);
        return departmentRepository.save(dept);
    }

    private void createService(ServiceDepartment dept, String name, String desc, String price, int mins) {
        WorkshopService svc = new WorkshopService();
        svc.setDepartmentId(dept.getId());
        svc.setName(name);
        svc.setSlug(toSlug(name));
        svc.setDescription(desc);
        svc.setBasePrice(new BigDecimal(price));
        svc.setEstimatedDurationMinutes(mins);
        svc.setActive(true);
        serviceRepository.save(svc);
    }

    private void seedMechanic(
            String fullName,
            String email,
            String phone,
            String password,
            String employeeCode,
            String deptName,
            List<String> specializations,
            int expYears,
            String expSummary,
            List<String> certs
    ) {
        User user = seedUser(fullName, email, phone, password, Role.MECHANIC);
        if (user != null && mechanicProfileRepository.findByUserId(user.getId()).isEmpty()) {
            ServiceDepartment dept = departmentRepository.findBySlugIgnoreCase(toSlug(deptName)).orElse(null);
            MechanicProfile profile = mechanicProfileRepository.findByEmployeeCodeIgnoreCase(employeeCode)
                    .orElseGet(MechanicProfile::new);
            profile.setUserId(user.getId());
            profile.setEmployeeCode(employeeCode);
            profile.setDepartmentId(dept != null ? dept.getId() : null);
            profile.setDepartment(dept != null ? dept.getName() : deptName);
            profile.setSpecializations(specializations);
            profile.setSpecialization(specializations.get(0));
            profile.setExperienceYears(expYears);
            profile.setExperienceSummary(expSummary);
            profile.setCertifications(certs);
            profile.setBio(expSummary);
            profile.setAvailable(true);
            mechanicProfileRepository.save(profile);
        }
    }

    private User seedUser(String fullName, String email, String phone, String rawPassword, Role role) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User user = new User();
            user.setFullName(fullName);
            user.setEmail(email);
            user.setPhone(phone);
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            user.setRole(role);
            user.setActive(true);
            return userRepository.save(user);
        });
    }

    private String toSlug(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }

    private void seedKnowledgeArticles(User fallbackAuthor) {
        if (knowledgeArticleRepository.count() > 0) {
            return;
        }
        String authorId = fallbackAuthor != null ? fallbackAuthor.getId() : null;
        createKnowledge(authorId, "AutoCare Editorial", "ADMIN",
                "When Should You Change Full Synthetic Engine Oil?",
                ArticleCategory.MAINTENANCE_ARTICLE,
                "Recommended intervals, oil viscosity checks, and severe driving symptoms.",
                "Modern synthetic engine oil typically protects engines for 8,000 to 12,000 km or 6 to 12 months. "
                        + "However, frequent short trips, stop-and-go city commuting, dusty highways, or towing accelerate additive breakdown. "
                        + "Check oil color and dipstick level monthly and replace the OEM oil filter with every oil change.",
                List.of("Engine Oil", "Periodic Maintenance"));
        createKnowledge(authorId, "Marcus Vance", "MECHANIC",
                "Diagnosing Squealing vs Grinding Brake Noises",
                ArticleCategory.COMMON_PROBLEM,
                "Know when wear indicators chirp versus when rotor damage is occurring.",
                "A high-pitched squeal during light braking often signals moisture buildup or the pad wear indicator tab reaching minimum thickness. "
                        + "A deep metallic grinding sound indicates the friction lining has worn away and the backing plate is contacting the brake rotor — schedule a workshop inspection immediately.",
                List.of("Brakes", "Safety"));
        createKnowledge(authorId, "AutoCare Service Desk", "ADMIN",
                "Does an Online Price Estimate or Photo Check Guarantee Repair Cost?",
                ArticleCategory.FAQ,
                "How workshop estimates, AI photo assessments, and final invoices differ.",
                "Online cost estimates and exterior photo damage checks provide preliminary guidance only. "
                        + "Hidden internal wear, electrical faults, or bent suspension geometry require an in-person multi-point workshop inspection before binding repair quotes are issued.",
                List.of("FAQ", "Billing", "Inspection"));
        createKnowledge(authorId, "AutoCare Detailing", "MECHANIC",
                "Tyre Pressure & Rotation Guide for Even Tread Wear",
                ArticleCategory.CAR_CARE_GUIDE,
                "Maintain PSI accuracy and 8,000 km rotations to extend tyre life.",
                "Check cold tyre pressure before long highway drives using the PSI decal inside the driver door jamb. "
                        + "Rotating tyres every 8,000 km along with 3D wheel alignment prevents premature shoulder wear and improves fuel economy.",
                List.of("Tyres", "Alignment", "Fuel Mileage"));
    }

    private void createKnowledge(
            String authorId,
            String authorName,
            String authorRole,
            String title,
            ArticleCategory category,
            String summary,
            String content,
            List<String> tags
    ) {
        KnowledgeArticle article = new KnowledgeArticle();
        article.setAuthorId(authorId);
        article.setAuthorName(authorName);
        article.setAuthorRole(authorRole);
        article.setTitle(title);
        article.setSlug(toSlug(title));
        article.setCategory(category);
        article.setSummary(summary);
        article.setContent(content);
        article.setTags(tags);
        article.setModerationStatus(ModerationStatus.APPROVED);
        article.setPublished(true);
        knowledgeArticleRepository.save(article);
    }
}
