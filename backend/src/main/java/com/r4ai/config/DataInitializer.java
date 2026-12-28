package com.r4ai.config;

import com.r4ai.model.CustomerOrder;
import com.r4ai.model.OrderStatus;
import com.r4ai.model.PolicyDocument;
import com.r4ai.rag.HybridPolicyRagService;
import com.r4ai.repository.CustomerOrderRepository;
import com.r4ai.repository.PolicyDocumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Seeds realistic orders across two users (USER-17 and USER-24) and company policy documents
 * to demonstrate RAG, tool calling, cross-user authorization boundaries, and HITL approvals.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final CustomerOrderRepository orderRepository;
    private final PolicyDocumentRepository policyRepository;
    private final HybridPolicyRagService ragService;

    public DataInitializer(
            CustomerOrderRepository orderRepository,
            PolicyDocumentRepository policyRepository,
            HybridPolicyRagService ragService) {
        this.orderRepository = orderRepository;
        this.policyRepository = policyRepository;
        this.ragService = ragService;
    }

    @Override
    public void run(String... args) {
        seedOrders();
        seedPolicies();
    }

    private void seedOrders() {
        if (orderRepository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now();
        List<CustomerOrder> orders = List.of(
                new CustomerOrder(
                        "ORD-101",
                        "USER-17",
                        "Noise-Cancelling Headphones Pro",
                        "ELECTRONICS",
                        new BigDecimal("4999.00"),
                        OrderStatus.SHIPPED,
                        today.minusDays(2),
                        null,
                        today.plusDays(2),
                        "TRK-IN-88412"
                ),
                new CustomerOrder(
                        "ORD-102",
                        "USER-17",
                        "Ergonomic Cotton Hoodie",
                        "APPAREL",
                        new BigDecimal("1899.00"),
                        OrderStatus.DELIVERED,
                        today.minusDays(24),
                        today.minusDays(20),
                        today.minusDays(20),
                        "TRK-IN-77109"
                ),
                new CustomerOrder(
                        "ORD-103",
                        "USER-17",
                        "Mechanical Keyboard 75%",
                        "ELECTRONICS",
                        new BigDecimal("6499.00"),
                        OrderStatus.PROCESSING,
                        today,
                        null,
                        today.plusDays(4),
                        "PENDING-DISPATCH"
                ),
                new CustomerOrder(
                        "ORD-104",
                        "USER-17",
                        "4K USB-C Smart Monitor",
                        "ELECTRONICS",
                        new BigDecimal("18999.00"),
                        OrderStatus.DELIVERED,
                        today.minusDays(14),
                        today.minusDays(10),
                        today.minusDays(10),
                        "TRK-IN-66201"
                ),
                new CustomerOrder(
                        "ORD-999",
                        "USER-24",
                        "Ultra-Light Gaming Laptop",
                        "ELECTRONICS",
                        new BigDecimal("89999.00"),
                        OrderStatus.SHIPPED,
                        today.minusDays(1),
                        null,
                        today.plusDays(3),
                        "TRK-IN-99210"
                )
        );
        orderRepository.saveAll(orders);
        log.info("Seeded {} sample customer orders.", orders.size());
    }

    private void seedPolicies() {
        List<PolicyDocument> seeds = List.of(
                new PolicyDocument(
                        "general-return-policy",
                        "General Return Policy",
                        "RETURNS",
                        """
                        General Return Policy:
                        Standard non-electronic items (such as apparel, home goods, and accessories) may be returned within 30 days of delivery.
                        Items must be unused, unwashed, and have original tags attached.
                        Approved refunds are processed back to the original payment method within 5 to 7 business days after inspection.
                        """,
                        false
                ),
                new PolicyDocument(
                        "electronics-return-policy",
                        "Electronics Return & Exchange Policy",
                        "ELECTRONICS",
                        """
                        Electronics Return Policy:
                        Electronic products (including laptops, headphones, keyboards, and monitors) have a strict 7-day return and exchange window from the date of delivery.
                        After 7 days from delivery, electronic items are NOT eligible for standard return unless covered by a verified manufacturing defect warranty claim.
                        Original packaging, serial number label, and charger accessories must be included.
                        """,
                        false
                ),
                new PolicyDocument(
                        "cancellation-policy",
                        "Order Cancellation Policy",
                        "CANCELLATION",
                        """
                        Order Cancellation Policy:
                        Orders in PROCESSING status may be cancelled immediately upon customer confirmation, with a 100% refund initiated within 24 hours.
                        Once an order has transitioned to SHIPPED or DELIVERED status, it cannot be cancelled; customers must wait for delivery and initiate an eligible return instead.
                        """,
                        false
                ),
                new PolicyDocument(
                        "damaged-shipping-policy",
                        "Damaged Item & Shipping Escalation Policy",
                        "SHIPPING",
                        """
                        Damaged Item & Shipping Policy:
                        Standard shipping takes 3 to 5 business days after dispatch.
                        If a package arrives visibly damaged or the wrong item was delivered, customers should upload a clear photo of the parcel or product within 48 hours of delivery.
                        Visual damage claims supported by photo evidence qualify for priority replacement or instant store credit after human review.
                        """,
                        false
                )
        );

        for (PolicyDocument seed : seeds) {
            if (policyRepository.findBySourceKey(seed.getSourceKey()).isEmpty()) {
                policyRepository.save(seed);
            }
        }
        ragService.reindexAllPolicies();
    }
}
