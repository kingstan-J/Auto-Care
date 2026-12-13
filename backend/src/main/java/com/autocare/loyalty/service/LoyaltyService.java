package com.autocare.loyalty.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.loyalty.dto.LoyaltyDashboardResponse;
import com.autocare.loyalty.model.LoyaltyAccount;
import com.autocare.loyalty.model.LoyaltyTransaction;
import com.autocare.loyalty.model.RewardRedemption;
import com.autocare.loyalty.repository.LoyaltyAccountRepository;
import com.autocare.loyalty.repository.LoyaltyTransactionRepository;
import com.autocare.loyalty.repository.RewardRedemptionRepository;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class LoyaltyService {

    private static final List<RewardTemplate> CATALOG = List.of(
            new RewardTemplate("REWARD_OIL_15", "₹500 Service & Oil Filter Discount",
                    "Redeem for ₹500 off any scheduled mechanical or periodic maintenance invoice.", 150),
            new RewardTemplate("REWARD_WASH_FREE", "Complimentary Express Car Wash & Wax",
                    "Single-use workshop voucher for Car Washing and Detailing.", 250),
            new RewardTemplate("REWARD_PARTS_25", "₹750 Genuine Spare Parts Voucher",
                    "Applicable on eligible AutoCare genuine spare parts purchases.", 400),
            new RewardTemplate("REWARD_DIAG_VIP", "Full Diagnostic & Alignment Credit (₹1,500)",
                    "Comprehensive workshop inspection + wheel alignment credit.", 750)
    );

    private final LoyaltyAccountRepository accountRepository;
    private final LoyaltyTransactionRepository transactionRepository;
    private final RewardRedemptionRepository redemptionRepository;
    private final MongoTemplate mongoTemplate;
    private final NotificationService notificationService;

    public LoyaltyService(
            LoyaltyAccountRepository accountRepository,
            LoyaltyTransactionRepository transactionRepository,
            RewardRedemptionRepository redemptionRepository,
            MongoTemplate mongoTemplate,
            NotificationService notificationService
    ) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.redemptionRepository = redemptionRepository;
        this.mongoTemplate = mongoTemplate;
        this.notificationService = notificationService;
    }

    public LoyaltyAccount getOrCreateAccount(String customerId) {
        return accountRepository.findByCustomerId(customerId).orElseGet(() -> {
            LoyaltyAccount acc = new LoyaltyAccount();
            acc.setCustomerId(customerId);
            acc.setReferralCode("AC-" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT));
            acc.setTier("SILVER");
            try {
                return accountRepository.save(acc);
            } catch (DuplicateKeyException ex) {
                return accountRepository.findByCustomerId(customerId).orElseThrow();
            }
        });
    }

    public void awardForPaidInvoice(String customerId, String invoiceId, String invoiceNumber, BigDecimal finalAmount) {
        if (customerId == null || invoiceId == null || finalAmount == null) return;
        long points = Math.max(10L, finalAmount.divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR).longValue());
        awardIdempotent(
                customerId,
                "SERVICE_INVOICE:" + invoiceId,
                "WORKSHOP_SERVICE",
                points,
                "Earned " + points + " pts for paid service invoice " + invoiceNumber
        );
    }

    public void awardForPaidPartsOrder(String customerId, String orderId, String orderNumber, BigDecimal totalAmount) {
        if (customerId == null || orderId == null || totalAmount == null) return;
        long points = Math.max(5L, totalAmount.divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR).longValue());
        awardIdempotent(
                customerId,
                "PARTS_ORDER:" + orderId,
                "SPARE_PARTS_ORDER",
                points,
                "Earned " + points + " pts for paid spare-parts order " + orderNumber
        );
    }

    public void applyReferralOnRegistration(String newCustomerId, String referralCode) {
        if (referralCode == null || referralCode.isBlank()) return;
        LoyaltyAccount inviter = accountRepository.findByReferralCodeIgnoreCase(referralCode.trim()).orElse(null);
        if (inviter == null || inviter.getCustomerId().equals(newCustomerId)) {
            return;
        }
        LoyaltyAccount newAccount = getOrCreateAccount(newCustomerId);
        if (newAccount.getReferredByCustomerId() != null) {
            return;
        }
        newAccount.setReferredByCustomerId(inviter.getCustomerId());
        accountRepository.save(newAccount);

        awardIdempotent(newCustomerId, "REFERRAL_WELCOME:" + newCustomerId, "REFERRAL", 50L,
                "Welcome bonus (+50 pts) via referral code " + inviter.getReferralCode());
        awardIdempotent(inviter.getCustomerId(), "REFERRAL_INVITER:" + newCustomerId, "REFERRAL", 100L,
                "Referral reward (+100 pts) for inviting a new AutoCare customer");
    }

    public LoyaltyDashboardResponse getCustomerDashboard(String customerId) {
        LoyaltyAccount account = getOrCreateAccount(customerId);
        List<LoyaltyDashboardResponse.RewardCatalogItem> catalog = CATALOG.stream()
                .map(tpl -> new LoyaltyDashboardResponse.RewardCatalogItem(
                        tpl.code(),
                        tpl.title(),
                        tpl.description(),
                        tpl.points(),
                        account.getAvailablePoints() >= tpl.points()
                ))
                .toList();

        List<LoyaltyDashboardResponse.TransactionItem> txns = transactionRepository
                .findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(t -> new LoyaltyDashboardResponse.TransactionItem(
                        t.getId(), t.getSourceType(), t.getPointsDelta(), t.getDescription(), t.getCreatedAt()
                ))
                .toList();

        List<LoyaltyDashboardResponse.RedemptionItem> redemptions = redemptionRepository
                .findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(r -> new LoyaltyDashboardResponse.RedemptionItem(
                        r.getId(), r.getRewardCode(), r.getRewardTitle(), r.getPointsSpent(),
                        r.getVoucherCode(), r.getStatus(), r.getCreatedAt()
                ))
                .toList();

        return new LoyaltyDashboardResponse(
                account.getCustomerId(),
                account.getReferralCode(),
                account.getAvailablePoints(),
                account.getTotalEarnedPoints(),
                account.getTotalRedeemedPoints(),
                account.getTier(),
                catalog,
                txns,
                redemptions
        );
    }

    public LoyaltyDashboardResponse.RedemptionItem redeemReward(String customerId, String rewardCode) {
        RewardTemplate tpl = CATALOG.stream()
                .filter(c -> c.code().equalsIgnoreCase(rewardCode.trim()))
                .findFirst()
                .orElseThrow(() -> new BusinessException("Unsupported reward selection", HttpStatus.BAD_REQUEST));

        getOrCreateAccount(customerId);

        Query query = new Query(Criteria.where("customerId").is(customerId)
                .and("availablePoints").gte(tpl.points()));
        Update update = new Update()
                .inc("availablePoints", -tpl.points())
                .inc("totalRedeemedPoints", tpl.points());

        LoyaltyAccount updated = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                LoyaltyAccount.class
        );
        if (updated == null) {
            throw new BusinessException("Insufficient loyalty points to redeem " + tpl.title(), HttpStatus.BAD_REQUEST);
        }

        RewardRedemption redemption = new RewardRedemption();
        redemption.setCustomerId(customerId);
        redemption.setRewardCode(tpl.code());
        redemption.setRewardTitle(tpl.title());
        redemption.setPointsSpent(tpl.points());
        redemption.setVoucherCode("ACV-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT));
        redemption.setStatus("ACTIVE");
        RewardRedemption saved = redemptionRepository.save(redemption);

        LoyaltyTransaction debit = new LoyaltyTransaction();
        debit.setCustomerId(customerId);
        debit.setEventKey("REWARD_REDEEM:" + saved.getId());
        debit.setSourceType("REWARD_REDEMPTION");
        debit.setPointsDelta(-tpl.points());
        debit.setDescription("Redeemed " + tpl.title() + " (Voucher " + saved.getVoucherCode() + ")");
        transactionRepository.save(debit);

        notificationService.notify(
                customerId,
                NotificationType.LOYALTY_REWARD,
                "Reward Voucher Unlocked",
                "You redeemed " + tpl.title() + " for " + tpl.points() + " points. Voucher: " + saved.getVoucherCode(),
                saved.getId()
        );

        return new LoyaltyDashboardResponse.RedemptionItem(
                saved.getId(), saved.getRewardCode(), saved.getRewardTitle(),
                saved.getPointsSpent(), saved.getVoucherCode(), saved.getStatus(), saved.getCreatedAt()
        );
    }

    private void awardIdempotent(
            String customerId,
            String eventKey,
            String sourceType,
            long points,
            String description
    ) {
        if (points <= 0) return;
        getOrCreateAccount(customerId);

        LoyaltyTransaction txn = new LoyaltyTransaction();
        txn.setCustomerId(customerId);
        txn.setEventKey(eventKey);
        txn.setSourceType(sourceType);
        txn.setPointsDelta(points);
        txn.setDescription(description);
        try {
            transactionRepository.save(txn);
        } catch (DuplicateKeyException ex) {
            // Prevents duplicate rewards for the same invoice, order, or referral event
            return;
        }

        Query query = new Query(Criteria.where("customerId").is(customerId));
        Update update = new Update()
                .inc("availablePoints", points)
                .inc("totalEarnedPoints", points);
        LoyaltyAccount updated = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                LoyaltyAccount.class
        );
        if (updated != null) {
            String nextTier = computeTier(updated.getTotalEarnedPoints());
            if (!nextTier.equals(updated.getTier())) {
                updated.setTier(nextTier);
                accountRepository.save(updated);
            }
        }
    }

    private String computeTier(long totalEarned) {
        if (totalEarned >= 1000) return "PLATINUM";
        if (totalEarned >= 350) return "GOLD";
        return "SILVER";
    }

    private record RewardTemplate(String code, String title, String description, long points) {
    }
}
