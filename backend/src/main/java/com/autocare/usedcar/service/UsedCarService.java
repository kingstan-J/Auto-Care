package com.autocare.usedcar.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.customer.model.Customer;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.customer.service.CustomerService;
import com.autocare.inspection.dto.VehicleInspectionResponse;
import com.autocare.inspection.model.InspectionStatus;
import com.autocare.inspection.model.VehicleInspection;
import com.autocare.inspection.repository.VehicleInspectionRepository;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.usedcar.dto.CreateListingEnquiryRequest;
import com.autocare.usedcar.dto.CreateUsedCarListingRequest;
import com.autocare.usedcar.dto.ListingEnquiryResponse;
import com.autocare.usedcar.dto.ReplyEnquiryRequest;
import com.autocare.usedcar.dto.UsedCarListingResponse;
import com.autocare.usedcar.model.EnquiryStatus;
import com.autocare.usedcar.model.EnquiryType;
import com.autocare.usedcar.model.ListingEnquiry;
import com.autocare.usedcar.model.UsedCarListing;
import com.autocare.usedcar.model.UsedCarListingStatus;
import com.autocare.usedcar.repository.ListingEnquiryRepository;
import com.autocare.usedcar.repository.UsedCarListingRepository;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class UsedCarService {

    private final UsedCarListingRepository listingRepository;
    private final ListingEnquiryRepository enquiryRepository;
    private final VehicleInspectionRepository inspectionRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final NotificationService notificationService;

    public UsedCarService(
            UsedCarListingRepository listingRepository,
            ListingEnquiryRepository enquiryRepository,
            VehicleInspectionRepository inspectionRepository,
            UserRepository userRepository,
            CustomerRepository customerRepository,
            CustomerService customerService,
            NotificationService notificationService
    ) {
        this.listingRepository = listingRepository;
        this.enquiryRepository = enquiryRepository;
        this.inspectionRepository = inspectionRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.customerService = customerService;
        this.notificationService = notificationService;
    }

    public List<UsedCarListingResponse> searchPublicListings(
            String search,
            String brand,
            String model,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer minYear,
            Integer maxYear,
            String fuelType,
            String transmission,
            Long maxKm,
            String location,
            String sort
    ) {
        String q = normalizeLower(search);
        String brandQ = normalizeLower(brand);
        String modelQ = normalizeLower(model);
        String fuelQ = normalizeLower(fuelType);
        String transQ = normalizeLower(transmission);
        String locQ = normalizeLower(location);

        Comparator<UsedCarListing> comparator = switch (sort == null ? "newest" : sort) {
            case "price_asc" -> Comparator.comparing(UsedCarListing::getExpectedPrice, Comparator.nullsLast(BigDecimal::compareTo));
            case "price_desc" -> Comparator.comparing(UsedCarListing::getExpectedPrice, Comparator.nullsLast(BigDecimal::compareTo)).reversed();
            default -> Comparator.comparing(UsedCarListing::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
        };

        return listingRepository.findAllByStatusOrderByCreatedAtDesc(UsedCarListingStatus.ACTIVE).stream()
                .filter(c -> q.isEmpty()
                        || containsIgnoreCase(c.getTitle(), q)
                        || containsIgnoreCase(c.getBrand(), q)
                        || containsIgnoreCase(c.getModel(), q)
                        || containsIgnoreCase(c.getVariant(), q)
                        || containsIgnoreCase(c.getLocation(), q))
                .filter(c -> brandQ.isEmpty() || containsIgnoreCase(c.getBrand(), brandQ))
                .filter(c -> modelQ.isEmpty() || containsIgnoreCase(c.getModel(), modelQ))
                .filter(c -> minPrice == null || (c.getExpectedPrice() != null && c.getExpectedPrice().compareTo(minPrice) >= 0))
                .filter(c -> maxPrice == null || (c.getExpectedPrice() != null && c.getExpectedPrice().compareTo(maxPrice) <= 0))
                .filter(c -> minYear == null || c.getManufacturingYear() >= minYear)
                .filter(c -> maxYear == null || c.getManufacturingYear() <= maxYear)
                .filter(c -> fuelQ.isEmpty() || "all".equals(fuelQ) || containsIgnoreCase(c.getFuelType(), fuelQ))
                .filter(c -> transQ.isEmpty() || "all".equals(transQ) || containsIgnoreCase(c.getTransmission(), transQ))
                .filter(c -> maxKm == null || c.getKilometresDriven() <= maxKm)
                .filter(c -> locQ.isEmpty() || containsIgnoreCase(c.getLocation(), locQ) || containsIgnoreCase(c.getSellerCity(), locQ))
                .sorted(comparator)
                .map(c -> UsedCarListingResponse.from(c, false, resolvePublishedInspection(c)))
                .toList();
    }

    public UsedCarListingResponse getPublicListing(String listingId) {
        UsedCarListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Used car listing not found"));
        if (listing.getStatus() == UsedCarListingStatus.INACTIVE) {
            throw new ResourceNotFoundException("This used car listing is currently inactive");
        }
        return UsedCarListingResponse.from(listing, false, resolvePublishedInspection(listing));
    }

    public List<UsedCarListingResponse> listCustomerOwnListings(String sellerId) {
        return listingRepository.findAllBySellerIdOrderByCreatedAtDesc(sellerId).stream()
                .map(c -> UsedCarListingResponse.from(c, true, resolvePublishedInspection(c)))
                .toList();
    }

    public UsedCarListingResponse createListing(CreateUsedCarListingRequest request, String sellerId) {
        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));
        Customer profile = customerRepository.findByUserId(sellerId).orElse(null);

        UsedCarListing listing = new UsedCarListing();
        listing.setListingCode(generateListingCode());
        listing.setSellerId(seller.getId());
        listing.setSellerName(seller.getFullName());
        listing.setSellerCity(profile != null && profile.getCity() != null ? profile.getCity() : request.location().trim());
        listing.setWorkshopOwned(false);
        listing.setStatus(UsedCarListingStatus.ACTIVE);
        applyListingFields(listing, request);

        UsedCarListing saved = listingRepository.save(listing);
        return UsedCarListingResponse.from(saved, true, null);
    }

    public UsedCarListingResponse updateListing(String listingId, CreateUsedCarListingRequest request, String sellerId) {
        UsedCarListing listing = getOwnedListing(listingId, sellerId);
        applyListingFields(listing, request);
        UsedCarListing saved = listingRepository.save(listing);
        return UsedCarListingResponse.from(saved, true, resolvePublishedInspection(saved));
    }

    public UsedCarListingResponse updateListingStatus(String listingId, UsedCarListingStatus targetStatus, String sellerId) {
        UsedCarListing listing = getOwnedListing(listingId, sellerId);
        listing.setStatus(targetStatus);
        UsedCarListing saved = listingRepository.save(listing);
        return UsedCarListingResponse.from(saved, true, resolvePublishedInspection(saved));
    }

    public List<UsedCarListingResponse> listFavourites(String customerId) {
        Customer customer = customerService.createProfileForUser(customerId, null, null);
        List<String> ids = customer.getFavouriteListingIds();
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Map<String, UsedCarListing> map = listingRepository.findAllById(ids).stream()
                .filter(c -> c.getStatus() != UsedCarListingStatus.INACTIVE)
                .collect(Collectors.toMap(UsedCarListing::getId, Function.identity()));
        List<UsedCarListingResponse> result = new ArrayList<>();
        for (String id : ids) {
            UsedCarListing car = map.get(id);
            if (car != null) {
                result.add(UsedCarListingResponse.from(car, false, resolvePublishedInspection(car)));
            }
        }
        return result;
    }

    public List<UsedCarListingResponse> addFavourite(String customerId, String listingId) {
        UsedCarListing car = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Used car listing not found"));
        if (car.getStatus() == UsedCarListingStatus.INACTIVE) {
            throw new BusinessException("Cannot save an inactive listing", HttpStatus.BAD_REQUEST);
        }
        Customer customer = customerService.createProfileForUser(customerId, null, null);
        List<String> ids = new ArrayList<>(customer.getFavouriteListingIds());
        if (!ids.contains(listingId)) {
            ids.add(0, listingId);
            customer.setFavouriteListingIds(ids);
            customerRepository.save(customer);
        }
        return listFavourites(customerId);
    }

    public List<UsedCarListingResponse> removeFavourite(String customerId, String listingId) {
        Customer customer = customerService.createProfileForUser(customerId, null, null);
        List<String> ids = new ArrayList<>(customer.getFavouriteListingIds());
        if (ids.remove(listingId)) {
            customer.setFavouriteListingIds(ids);
            customerRepository.save(customer);
        }
        return listFavourites(customerId);
    }

    public ListingEnquiryResponse sendEnquiry(
            String listingId,
            String buyerId,
            CreateListingEnquiryRequest request
    ) {
        UsedCarListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Used car listing not found"));
        if (listing.getStatus() != UsedCarListingStatus.ACTIVE) {
            throw new BusinessException("Enquiries are only accepted on active vehicle listings", HttpStatus.BAD_REQUEST);
        }
        if (listing.getSellerId().equals(buyerId)) {
            throw new BusinessException("You cannot send a buyer enquiry on your own listing", HttpStatus.BAD_REQUEST);
        }
        if (request.type() == EnquiryType.TEST_DRIVE && request.preferredTestDriveDate() == null) {
            throw new BusinessException("Please choose a preferred date for a test drive request", HttpStatus.BAD_REQUEST);
        }

        User buyer = userRepository.findById(buyerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));

        ListingEnquiry enquiry = new ListingEnquiry();
        enquiry.setListingId(listing.getId());
        enquiry.setListingCode(listing.getListingCode());
        enquiry.setListingTitle(listing.getTitle());
        enquiry.setSellerId(listing.getSellerId());
        enquiry.setBuyerId(buyer.getId());
        enquiry.setBuyerName(buyer.getFullName());
        enquiry.setType(request.type());
        enquiry.setMessage(request.message().trim());
        enquiry.setPreferredTestDriveDate(request.preferredTestDriveDate());
        enquiry.setPreferredContactNote(trimToNull(request.preferredContactNote()));
        enquiry.setStatus(EnquiryStatus.OPEN);
        ListingEnquiry saved = enquiryRepository.save(enquiry);

        notificationService.notify(
                listing.getSellerId(),
                NotificationType.LISTING_ENQUIRY,
                "New Used Car Enquiry (" + request.type() + ")",
                "A buyer sent a " + request.type() + " request on your " + listing.getTitle() + ".",
                saved.getId()
        );
        return ListingEnquiryResponse.from(saved);
    }

    public List<ListingEnquiryResponse> listSentEnquiries(String buyerId) {
        return enquiryRepository.findAllByBuyerIdOrderByCreatedAtDesc(buyerId).stream()
                .map(ListingEnquiryResponse::from)
                .toList();
    }

    public List<ListingEnquiryResponse> listReceivedEnquiries(String sellerId) {
        return enquiryRepository.findAllBySellerIdOrderByCreatedAtDesc(sellerId).stream()
                .map(ListingEnquiryResponse::from)
                .toList();
    }

    public ListingEnquiryResponse replyToEnquiry(
            String enquiryId,
            String sellerId,
            ReplyEnquiryRequest request
    ) {
        ListingEnquiry eq = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing enquiry not found"));
        if (!eq.getSellerId().equals(sellerId)) {
            throw new BusinessException("You can only respond to enquiries for your own listings", HttpStatus.FORBIDDEN);
        }

        eq.setSellerReply(request.sellerReply().trim());
        eq.setRepliedAt(Instant.now());
        if (request.status() != null) {
            eq.setStatus(request.status());
        } else {
            eq.setStatus(eq.getType() == EnquiryType.TEST_DRIVE
                    ? EnquiryStatus.TEST_DRIVE_SCHEDULED
                    : EnquiryStatus.RESPONDED);
        }
        ListingEnquiry saved = enquiryRepository.save(eq);

        notificationService.notify(
                eq.getBuyerId(),
                NotificationType.LISTING_ENQUIRY,
                "Seller Replied to Your Enquiry",
                "Seller responded regarding " + eq.getListingTitle() + ": \"" + saved.getSellerReply() + "\"",
                saved.getId()
        );
        return ListingEnquiryResponse.from(saved);
    }

    private VehicleInspectionResponse resolvePublishedInspection(UsedCarListing listing) {
        if (listing.getPublishedInspectionId() == null) {
            return null;
        }
        VehicleInspection insp = inspectionRepository.findById(listing.getPublishedInspectionId()).orElse(null);
        if (insp == null || insp.getStatus() != InspectionStatus.PUBLISHED) {
            return null;
        }
        return VehicleInspectionResponse.from(insp, false);
    }

    private UsedCarListing getOwnedListing(String listingId, String sellerId) {
        UsedCarListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Used car listing not found"));
        if (!listing.getSellerId().equals(sellerId)) {
            throw new BusinessException("You do not have permission to modify this vehicle listing", HttpStatus.FORBIDDEN);
        }
        return listing;
    }

    private void applyListingFields(UsedCarListing listing, CreateUsedCarListingRequest request) {
        String brand = request.brand().trim();
        String model = request.model().trim();
        String variant = trimToNull(request.variant());
        String autoTitle = request.manufacturingYear() + " " + brand + " " + model
                + (variant != null ? " " + variant : "");
        listing.setTitle(request.title() != null && !request.title().isBlank()
                ? request.title().trim()
                : autoTitle);
        listing.setBrand(brand);
        listing.setModel(model);
        listing.setVariant(variant);
        listing.setManufacturingYear(request.manufacturingYear());
        listing.setKilometresDriven(request.kilometresDriven());
        listing.setFuelType(request.fuelType().trim());
        listing.setTransmission(request.transmission().trim());
        listing.setOwnershipCount(request.ownershipCount());
        listing.setExpectedPrice(request.expectedPrice().setScale(2, RoundingMode.HALF_UP));
        listing.setLocation(request.location().trim());
        listing.setInsuranceDetails(trimToNull(request.insuranceDetails()));
        listing.setRegistrationDetails(request.registrationDetails().trim().toUpperCase(Locale.ROOT));
        listing.setColor(trimToNull(request.color()));
        listing.setDescription(request.description().trim());
        listing.setImages(request.images() != null
                ? request.images().stream().filter(s -> s != null && !s.isBlank()).map(String::trim).toList()
                : List.of());
    }

    private String generateListingCode() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String rand = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "UC-" + datePart + "-" + rand;
    }

    private String normalizeLower(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private boolean containsIgnoreCase(String field, String needle) {
        return field != null && field.toLowerCase(Locale.ROOT).contains(needle);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
