package com.pugazhtex.service;

import com.pugazhtex.dto.EnquiryDto.*;
import com.pugazhtex.dto.PageResponse;
import com.pugazhtex.exception.ResourceNotFoundException;
import com.pugazhtex.model.*;
import com.pugazhtex.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class EnquiryService {

    private static final Logger log = LoggerFactory.getLogger(EnquiryService.class);
    public static final long AUTO_CLOSE_DAYS = 7L;

    private final EnquiryRepository enquiryRepository;
    private final EnquiryMessageRepository enquiryMessageRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public EnquiryService(
            EnquiryRepository enquiryRepository,
            EnquiryMessageRepository enquiryMessageRepository,
            UserRepository userRepository,
            ProductRepository productRepository,
            Clock clock) {
        this.enquiryRepository = enquiryRepository;
        this.enquiryMessageRepository = enquiryMessageRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.clock = clock;
    }

    /**
     * Customer creates a new product enquiry.
     * Backend strictly assigns initial status = NEW and generates a unique reference ID.
     */
    @Transactional
    public EnquiryResponse createEnquiry(Long userId, CreateEnquiryRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "ID", userId));

        Product product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", "ID", req.getProductId()));

        String ref;
        do {
            ref = "ENQ-2026-" + String.format("%04d", random.nextInt(10000));
        } while (enquiryRepository.findByEnquiryReference(ref).isPresent());

        Enquiry enquiry = new Enquiry();
        enquiry.setEnquiryReference(ref);
        enquiry.setUser(user);
        enquiry.setProduct(product);
        enquiry.setProductName(product.getName());
        enquiry.setStatus(EnquiryStatus.NEW);
        enquiry.setLastAdminReplyAt(null);
        enquiry.setClosedAt(null);

        Enquiry saved = enquiryRepository.save(enquiry);

        EnquiryMessage initialMessage = new EnquiryMessage(
                saved,
                user,
                Role.MEMBER,
                user.getFullName(),
                req.getMessage().trim()
        );
        enquiryMessageRepository.save(initialMessage);
        saved.getMessages().add(initialMessage);

        return new EnquiryResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<EnquiryResponse> getMyEnquiries(Long userId, Pageable pageable) {
        Page<Enquiry> page = enquiryRepository.findByUser_IdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(page, mapEnquiriesWithBatchMessages(page.getContent()));
    }

    @Transactional(readOnly = true)
    public EnquiryResponse getEnquiryById(Long enquiryId, Long currentUserId, Role currentUserRole) {
        Enquiry enquiry = enquiryRepository.findDetailById(enquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Enquiry", "ID", enquiryId));

        if (currentUserRole == Role.MEMBER && !enquiry.getUser().getId().equals(currentUserId)) {
            throw new AccessDeniedException("Unauthorized to view this enquiry");
        }

        return new EnquiryResponse(enquiry);
    }

    /**
     * Customer follow-up within an open enquiry conversation.
     * Automatically resets status to NEW so it returns to admin's active attention queue.
     * Rejected if the enquiry is already permanently CLOSED.
     */
    @Transactional
    public EnquiryResponse customerSendMessage(Long enquiryId, Long userId, EnquiryReplyRequest req) {
        Enquiry enquiry = enquiryRepository.findByIdWithLock(enquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Enquiry", "ID", enquiryId));

        if (!enquiry.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Unauthorized to reply to this enquiry");
        }

        if (enquiry.getStatus() == EnquiryStatus.CLOSED) {
            throw new IllegalStateException("This enquiry is permanently CLOSED. Please submit a new product enquiry to start a fresh conversation.");
        }

        User user = enquiry.getUser();
        EnquiryMessage message = new EnquiryMessage(
                enquiry,
                user,
                Role.MEMBER,
                user.getFullName(),
                req.getMessage().trim()
        );
        enquiryMessageRepository.save(message);
        enquiry.getMessages().add(message);

        // Customer follow-up automatically moves status back to NEW
        enquiry.setStatus(EnquiryStatus.NEW);
        Enquiry saved = enquiryRepository.save(enquiry);

        return new EnquiryResponse(saved);
    }

    // Admin Operations
    @Transactional(readOnly = true)
    public PageResponse<EnquiryResponse> getAllEnquiries(EnquiryStatus status, Pageable pageable) {
        Page<Enquiry> page = (status != null)
                ? enquiryRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : enquiryRepository.findAllByOrderByCreatedAtDesc(pageable);

        return PageResponse.of(page, mapEnquiriesWithBatchMessages(page.getContent()));
    }

    private List<EnquiryResponse> mapEnquiriesWithBatchMessages(List<Enquiry> enquiries) {
        if (enquiries == null || enquiries.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = enquiries.stream().map(Enquiry::getId).collect(Collectors.toList());
        Map<Long, List<EnquiryMessage>> messagesByEnquiryId = enquiryMessageRepository
                .findByEnquiry_IdInOrderByCreatedAtAsc(ids)
                .stream()
                .collect(Collectors.groupingBy(EnquiryMessage::getEnquiryId));

        return enquiries.stream()
                .map(e -> new EnquiryResponse(e, messagesByEnquiryId.getOrDefault(e.getId(), Collections.emptyList())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EnquiryResponse getAdminEnquiryById(Long enquiryId) {
        Enquiry enquiry = enquiryRepository.findDetailById(enquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Enquiry", "ID", enquiryId));
        return new EnquiryResponse(enquiry);
    }

    /**
     * Admin replies to an active enquiry.
     * Automatically transitions status to REPLIED and records lastAdminReplyAt to start a fresh 7-day countdown.
     * Permanently CLOSED enquiries cannot be replied to or reopened.
     */
    @Transactional
    public EnquiryResponse adminReply(Long enquiryId, Long adminUserId, EnquiryReplyRequest req) {
        Enquiry enquiry = enquiryRepository.findByIdWithLock(enquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Enquiry", "ID", enquiryId));

        if (enquiry.getStatus() == EnquiryStatus.CLOSED) {
            throw new IllegalStateException("This enquiry is permanently CLOSED and cannot be modified or reopened.");
        }

        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user", "ID", adminUserId));

        if (admin.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only administrators can reply to enquiries");
        }

        EnquiryMessage reply = new EnquiryMessage(
                enquiry,
                admin,
                Role.ADMIN,
                "Pugazh Tex Boutique Admin (" + admin.getFullName() + ")",
                req.getMessage().trim()
        );
        enquiryMessageRepository.save(reply);
        enquiry.getMessages().add(reply);

        // Automatically set status to REPLIED and record latest admin reply timestamp
        enquiry.setStatus(EnquiryStatus.REPLIED);
        enquiry.setLastAdminReplyAt(LocalDateTime.now(clock));
        Enquiry saved = enquiryRepository.save(enquiry);

        return new EnquiryResponse(saved);
    }

    /**
     * Manual enquiry status updates are strictly prohibited.
     * All lifecycle transitions (NEW -> REPLIED -> CLOSED, REPLIED -> NEW) are automated by backend rules.
     */
    public EnquiryResponse rejectManualStatusChange(Long enquiryId) {
        // Verify enquiry exists so missing IDs still return 404
        Enquiry enquiry = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Enquiry", "ID", enquiryId));

        if (enquiry.getStatus() == EnquiryStatus.CLOSED) {
            throw new IllegalStateException("Enquiry #" + enquiry.getEnquiryReference()
                    + " is permanently CLOSED and cannot be reopened or changed.");
        }
        throw new IllegalStateException("Manual enquiry status changes are disabled. "
                + "Statuses transition automatically: NEW on customer message, REPLIED on admin response, and CLOSED after 7 days of inactivity.");
    }

    /**
     * Automatically closes REPLIED enquiries where 7 full days have elapsed since lastAdminReplyAt
     * without a customer follow-up. Uses current injectable Clock for deterministic testing.
     */
    @Transactional
    public int closeExpiredRepliedEnquiries() {
        return closeExpiredRepliedEnquiriesAt(LocalDateTime.now(clock));
    }

    /**
     * Executes atomic conditional close as of the specified reference timestamp (used by scheduler & deterministic tests).
     */
    @Transactional
    public int closeExpiredRepliedEnquiriesAt(LocalDateTime referenceNow) {
        LocalDateTime cutoff = referenceNow.minusDays(AUTO_CLOSE_DAYS);
        int closedCount = enquiryRepository.closeExpiredRepliedEnquiries(cutoff, referenceNow);
        if (closedCount > 0) {
            log.info("Auto-closed {} REPLIED enquiry/enquiries inactive since before {}", closedCount, cutoff);
        }
        return closedCount;
    }
}
