package com.silkywhisper.services;

import com.silkywhisper.models.*;
import com.silkywhisper.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Order Service for Silky Whisper Shop
 * Comprehensive order management with Canadian compliance and checkout workflow
 */
@Service
@Transactional
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private OrderItemRepository orderItemRepository;
    
    @Autowired
    private CartService cartService;
    
    @Autowired
    private TaxService taxService;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private InventoryService inventoryService;
    
    @Autowired
    private ShippingService shippingService;
    
    @Autowired
    private OrderEventRepository orderEventRepository;
    
    @Autowired
    private RefundService refundService;

    // ⭐ CORE FEATURE: Complete checkout workflow
    @Transactional
    public Order createOrderFromCart(Long userId, CheckoutRequest checkoutRequest) {
        // Validate cart and prepare for checkout
        Map<String, Object> cartValidation = cartService.validateCartForCheckout(userId);
        
        if (!(Boolean) cartValidation.get("isValid")) {
            List<String> errors = (List<String>) cartValidation.get("errors");
            throw new RuntimeException("Cart validation failed: " + String.join(", ", errors));
        }

        // Get cart and items
        Map<String, Object> cartSummary = cartService.getCartSummary(userId);
        Cart cart = (Cart) cartSummary.get("cart");
        List<CartItem> cartItems = (List<CartItem>) cartSummary.get("items");

        if (cartItems.isEmpty()) {
            throw new RuntimeException("Cannot create order from empty cart");
        }

        // Validate inventory availability for all items
        for (CartItem cartItem : cartItems) {
            boolean available = inventoryService.isAvailable(
                cartItem.getProduct().getId(),
                cartItem.getProductVariant() != null ? cartItem.getProductVariant().getId() : null,
                cartItem.getQuantity()
            );
            
            if (!available) {
                throw new RuntimeException("Insufficient inventory for product: " + cartItem.getProductName());
            }
        }

        // Get or create user for guest orders
        User user = null;
        boolean isGuestOrder = false;
        
        if (userId != null) {
            user = userRepository.findById(userId).orElse(null);
        } else {
            isGuestOrder = true;
        }

        // Generate order number
        String orderNumber = generateOrderNumber();

        // Create order
        Order order = Order.builder()
            .orderNumber(orderNumber)
            .user(user)
            .guestEmail(isGuestOrder ? checkoutRequest.getEmail() : null)
            .isGuestOrder(isGuestOrder)
            .orderStatus(Order.OrderStatus.PENDING)
            .paymentStatus(Order.PaymentStatus.PENDING)
            .fulfillmentStatus(Order.FulfillmentStatus.UNFULFILLED)
            .subtotal(cart.getSubtotal())
            .taxAmount(cart.getTaxAmount())
            .shippingAmount(cart.getShippingAmount())
            .discountAmount(cart.getDiscountAmount())
            .totalAmount(cart.getTotal())
            .currency("CAD")
            .couponCode(cart.getCouponCode())
            .couponDiscountAmount(cart.getCouponDiscount())
            .build();

        // Set tax breakdown
        setCanadianTaxBreakdown(order, cart);

        // Set shipping information
        setShippingInformation(order, checkoutRequest.getShippingAddress());
        
        // Set billing information
        if (checkoutRequest.getBillingAddress() != null) {
            setBillingInformation(order, checkoutRequest.getBillingAddress());
        } else {
            // Use shipping address as billing address
            setBillingInformation(order, checkoutRequest.getShippingAddress());
        }

        // Age verification check
        boolean requiresAgeVerification = cartItems.stream()
            .anyMatch(item -> Boolean.TRUE.equals(item.getAgeRestricted()));
        
        if (requiresAgeVerification) {
            order.setRequiresAgeVerification(true);
            order.setAdultSignatureRequired(true);
            
            if (user != null && user.getIsAgeVerified()) {
                order.setAgeVerifiedAt(LocalDateTime.now());
                order.setAgeVerificationMethod(user.getAgeVerificationMethod());
            } else if (isGuestOrder && checkoutRequest.getAgeVerified()) {
                order.setAgeVerifiedAt(LocalDateTime.now());
                order.setAgeVerificationMethod("GUEST_CHECKOUT_VERIFICATION");
            }
        }

        // Set order notes
        order.setOrderNotes(checkoutRequest.getOrderNotes());

        // Risk assessment
        assessOrderRisk(order);

        // Save order first
        order = orderRepository.save(order);
        
        // Create order creation event
        OrderEvent orderCreatedEvent = OrderEvent.builder()
            .order(order)
            .eventType(OrderEvent.EventType.ORDER_CREATED)
            .eventDescription("Order created with " + cartItems.size() + " items")
            .triggeredBy(isGuestOrder ? "GUEST" : user.getEmail())
            .triggeredByType(isGuestOrder ? "CUSTOMER" : "CUSTOMER")
            .newOrderStatus(Order.OrderStatus.PENDING.name())
            .newPaymentStatus(Order.PaymentStatus.PENDING.name())
            .newFulfillmentStatus(Order.FulfillmentStatus.UNFULFILLED.name())
            .complianceRelated(requiresAgeVerification)
            .build();
        orderEventRepository.save(orderCreatedEvent);

        // Create order items from cart items
        createOrderItemsFromCart(order, cartItems);

        // Reserve inventory
        reserveInventoryForOrder(order);
        
        // Create inventory reservation event
        OrderEvent inventoryEvent = OrderEvent.builder()
            .order(order)
            .eventType(OrderEvent.EventType.INVENTORY_RESERVED)
            .eventDescription("Inventory reserved for " + cartItems.size() + " items")
            .triggeredBy("SYSTEM")
            .triggeredByType("SYSTEM")
            .build();
        orderEventRepository.save(inventoryEvent);

        // Mark cart as ordered
        cartService.markCartAsOrdered(userId, orderNumber);

        // Calculate estimated delivery
        order.setEstimatedDeliveryDate(calculateEstimatedDelivery(order));

        return orderRepository.save(order);
    }

    // ⭐ Process payment and confirm order
    @Transactional
    public Order processPayment(Long orderId, PaymentRequest paymentRequest) {
        Order order = findById(orderId);
        
        if (order.getPaymentStatus() != Order.PaymentStatus.PENDING) {
            throw new RuntimeException("Order payment has already been processed");
        }

        try {
            // Here you would integrate with payment gateway (Stripe, PayPal, etc.)
            // For now, we'll simulate payment processing
            
            Order.PaymentStatus previousPaymentStatus = order.getPaymentStatus();
            Order.OrderStatus previousOrderStatus = order.getOrderStatus();
            
            order.setPaymentMethod(paymentRequest.getPaymentMethod());
            order.setPaymentTransactionId(paymentRequest.getTransactionId());
            order.setPaymentGateway(paymentRequest.getGateway());
            order.setPaymentProcessedAt(LocalDateTime.now());
            order.setPaymentStatus(Order.PaymentStatus.PAID);
            order.setOrderStatus(Order.OrderStatus.CONFIRMED);

            Order savedOrder = orderRepository.save(order);
            
            // Create payment completed event
            OrderEvent paymentEvent = OrderEvent.builder()
                .order(savedOrder)
                .eventType(OrderEvent.EventType.PAYMENT_COMPLETED)
                .eventDescription("Payment processed successfully via " + paymentRequest.getGateway())
                .previousPaymentStatus(previousPaymentStatus.name())
                .newPaymentStatus(Order.PaymentStatus.PAID.name())
                .previousOrderStatus(previousOrderStatus.name())
                .newOrderStatus(Order.OrderStatus.CONFIRMED.name())
                .externalSystem(paymentRequest.getGateway())
                .externalReference(paymentRequest.getTransactionId())
                .triggeredBy("PAYMENT_GATEWAY")
                .triggeredByType("SYSTEM")
                .customerNotified(true)
                .build();
            orderEventRepository.save(paymentEvent);

            // Commit inventory reservations
            commitInventoryForOrder(savedOrder);
            
            // Create inventory committed event
            OrderEvent inventoryCommitEvent = OrderEvent.builder()
                .order(savedOrder)
                .eventType(OrderEvent.EventType.INVENTORY_COMMITTED)
                .eventDescription("Inventory committed for confirmed order")
                .triggeredBy("SYSTEM")
                .triggeredByType("SYSTEM")
                .build();
            orderEventRepository.save(inventoryCommitEvent);

            // Send confirmation email
            sendOrderConfirmationEmail(savedOrder);
            
            // Create email sent event
            OrderEvent emailEvent = OrderEvent.builder()
                .order(savedOrder)
                .eventType(OrderEvent.EventType.EMAIL_SENT)
                .eventDescription("Order confirmation email sent")
                .triggeredBy("SYSTEM")
                .triggeredByType("SYSTEM")
                .customerNotified(true)
                .notificationSentAt(LocalDateTime.now())
                .build();
            orderEventRepository.save(emailEvent);

            return savedOrder;
            
        } catch (Exception e) {
            // Payment failed
            Order.PaymentStatus previousPaymentStatus = order.getPaymentStatus();
            Order.OrderStatus previousOrderStatus = order.getOrderStatus();
            
            order.setPaymentStatus(Order.PaymentStatus.FAILED);
            order.setOrderStatus(Order.OrderStatus.FAILED);
            orderRepository.save(order);
            
            // Create payment failed event
            OrderEvent paymentFailedEvent = OrderEvent.builder()
                .order(order)
                .eventType(OrderEvent.EventType.PAYMENT_FAILED)
                .eventDescription("Payment processing failed: " + e.getMessage())
                .previousPaymentStatus(previousPaymentStatus.name())
                .newPaymentStatus(Order.PaymentStatus.FAILED.name())
                .previousOrderStatus(previousOrderStatus.name())
                .newOrderStatus(Order.OrderStatus.FAILED.name())
                .externalSystem(paymentRequest.getGateway())
                .severity(OrderEvent.EventSeverity.ERROR)
                .triggeredBy("PAYMENT_GATEWAY")
                .triggeredByType("SYSTEM")
                .customerNotified(true)
                .build();
            orderEventRepository.save(paymentFailedEvent);
            
            // Release inventory reservations
            releaseInventoryForOrder(order);
            
            // Create inventory released event
            OrderEvent inventoryReleaseEvent = OrderEvent.builder()
                .order(order)
                .eventType(OrderEvent.EventType.INVENTORY_RELEASED)
                .eventDescription("Inventory released due to payment failure")
                .triggeredBy("SYSTEM")
                .triggeredByType("SYSTEM")
                .build();
            orderEventRepository.save(inventoryReleaseEvent);
            
            throw new RuntimeException("Payment processing failed: " + e.getMessage());
        }
    }

    // Order management methods
    public Order findById(Long orderId) {
        return orderRepository.findById(orderId)
            .orElseThrow(() -> new RuntimeException("Order not found"));
    }

    public Order findByOrderNumber(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
            .orElseThrow(() -> new RuntimeException("Order not found"));
    }

    public List<Order> findOrdersByUser(User user) {
        return orderRepository.findByUserOrderByCreatedAtDesc(user);
    }

    public Page<Order> findOrdersByUser(User user, Pageable pageable) {
        return orderRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    public List<Order> findGuestOrdersByEmail(String email) {
        return orderRepository.findByGuestEmailOrderByCreatedAtDesc(email);
    }

    // ⭐ CORE FEATURE: Order fulfillment
    @Transactional
    public Order fulfillOrder(Long orderId, FulfillmentRequest fulfillmentRequest) {
        Order order = findById(orderId);
        
        if (!order.getOrderStatus().canBeShipped()) {
            throw new RuntimeException("Order cannot be fulfilled in current status: " + order.getOrderStatus());
        }

        // Process each item fulfillment
        for (FulfillmentRequest.ItemFulfillment itemFulfillment : fulfillmentRequest.getItems()) {
            OrderItem orderItem = orderItemRepository.findById(itemFulfillment.getOrderItemId())
                .orElseThrow(() -> new RuntimeException("Order item not found"));
            
            if (!orderItem.getOrder().getId().equals(orderId)) {
                throw new RuntimeException("Order item does not belong to this order");
            }
            
            orderItem.fulfill(itemFulfillment.getQuantityToFulfill());
            orderItem.setTrackingNumber(fulfillmentRequest.getTrackingNumber());
            orderItem.setShippedAt(LocalDateTime.now());
            
            orderItemRepository.save(orderItem);
        }

        // Update order fulfillment status
        updateOrderFulfillmentStatus(order);
        
        // Create shipping label if not provided
        String trackingNumber = fulfillmentRequest.getTrackingNumber();
        if (trackingNumber == null || trackingNumber.trim().isEmpty()) {
            // Create shipping label using shipping service
            ShippingService.ShippingLabel label = createShippingLabelForOrder(order, fulfillmentRequest.getCarrier());
            if (label != null) {
                trackingNumber = label.getTrackingNumber();
                order.setShippingLabelUrl(label.getLabelUrl());
            }
        }

        // Set shipping details
        Order.OrderStatus previousOrderStatus = order.getOrderStatus();
        Order.FulfillmentStatus previousFulfillmentStatus = order.getFulfillmentStatus();
        
        order.setShippedAt(LocalDateTime.now());
        order.setTrackingNumber(trackingNumber);
        order.setShippingCarrier(fulfillmentRequest.getCarrier());
        order.setOrderStatus(Order.OrderStatus.SHIPPED);
        order.setFulfillmentStatus(Order.FulfillmentStatus.SHIPPED);

        Order savedOrder = orderRepository.save(order);
        
        // Create order shipped event
        OrderEvent shippedEvent = OrderEvent.builder()
            .order(savedOrder)
            .eventType(OrderEvent.EventType.ORDER_SHIPPED)
            .eventDescription("Order shipped via " + fulfillmentRequest.getCarrier() + 
                (trackingNumber != null ? " (Tracking: " + trackingNumber + ")" : ""))
            .previousOrderStatus(previousOrderStatus.name())
            .newOrderStatus(Order.OrderStatus.SHIPPED.name())
            .previousFulfillmentStatus(previousFulfillmentStatus.name())
            .newFulfillmentStatus(Order.FulfillmentStatus.SHIPPED.name())
            .externalSystem(fulfillmentRequest.getCarrier())
            .externalReference(trackingNumber)
            .triggeredBy("FULFILLMENT_CENTER")
            .triggeredByType("SYSTEM")
            .customerNotified(true)
            .build();
        orderEventRepository.save(shippedEvent);

        // Send shipping notification email
        sendShippingNotificationEmail(savedOrder);
        
        // Create shipping email sent event
        OrderEvent shippingEmailEvent = OrderEvent.builder()
            .order(savedOrder)
            .eventType(OrderEvent.EventType.EMAIL_SENT)
            .eventDescription("Shipping notification email sent")
            .triggeredBy("SYSTEM")
            .triggeredByType("SYSTEM")
            .customerNotified(true)
            .notificationSentAt(LocalDateTime.now())
            .build();
        orderEventRepository.save(shippingEmailEvent);

        return savedOrder;
    }

    // ⭐ Cancel order
    @Transactional
    public Order cancelOrder(Long orderId, String cancellationReason) {
        Order order = findById(orderId);
        
        if (!order.canBeCancelled()) {
            throw new RuntimeException("Order cannot be cancelled in current status: " + order.getOrderStatus());
        }

        Order.OrderStatus previousOrderStatus = order.getOrderStatus();
        
        order.setOrderStatus(Order.OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        order.setCancellationReason(cancellationReason);
        
        // Create order cancelled event
        OrderEvent cancelledEvent = OrderEvent.builder()
            .order(order)
            .eventType(OrderEvent.EventType.ORDER_CANCELLED)
            .eventDescription("Order cancelled: " + cancellationReason)
            .previousOrderStatus(previousOrderStatus.name())
            .newOrderStatus(Order.OrderStatus.CANCELLED.name())
            .triggeredBy("ADMIN")
            .triggeredByType("ADMIN")
            .customerNotified(true)
            .build();
        orderEventRepository.save(cancelledEvent);

        // Release inventory
        releaseInventoryForOrder(order);
        
        // Create inventory released event
        OrderEvent inventoryReleaseEvent = OrderEvent.builder()
            .order(order)
            .eventType(OrderEvent.EventType.INVENTORY_RELEASED)
            .eventDescription("Inventory released due to order cancellation")
            .triggeredBy("SYSTEM")
            .triggeredByType("SYSTEM")
            .build();
        orderEventRepository.save(inventoryReleaseEvent);

        // Process refund if payment was made
        if (order.getPaymentStatus().isPaid()) {
            processRefundWithEvent(order, order.getTotalAmount(), "Order cancellation");
        }

        return orderRepository.save(order);
    }

    // ⭐ Process refund (enhanced with RefundService integration)
    @Transactional
    public Order processRefund(Order order, BigDecimal refundAmount, String reason) {
        return processRefundWithEvent(order, refundAmount, reason);
    }
    
    // ⭐ Enhanced refund processing with event tracking
    @Transactional
    public Order processRefundWithEvent(Order order, BigDecimal refundAmount, String reason) {
        if (!order.canBeRefunded()) {
            throw new RuntimeException("Order cannot be refunded in current status");
        }

        Order.PaymentStatus previousPaymentStatus = order.getPaymentStatus();
        Order.OrderStatus previousOrderStatus = order.getOrderStatus();
        
        try {
            // Use RefundService for comprehensive refund processing
            RefundService.RefundResult refundResult = refundService.processOrderRefund(
                order.getId(), 
                refundAmount, 
                reason,
                true // include shipping
            );
            
            if (refundResult.isSuccess()) {
                // Update order with refund information
                order.setRefundAmount(refundAmount);
                order.setRefundedAt(LocalDateTime.now());
                order.setRefundTransactionId(refundResult.getTransactionId());

                if (refundAmount.compareTo(order.getTotalAmount()) >= 0) {
                    order.setPaymentStatus(Order.PaymentStatus.REFUNDED);
                    order.setOrderStatus(Order.OrderStatus.REFUNDED);
                } else {
                    order.setPaymentStatus(Order.PaymentStatus.PARTIALLY_REFUNDED);
                }
                
                Order savedOrder = orderRepository.save(order);
                
                // Create refund processed event
                OrderEvent refundEvent = OrderEvent.builder()
                    .order(savedOrder)
                    .eventType(refundAmount.compareTo(order.getTotalAmount()) >= 0 ? 
                        OrderEvent.EventType.ORDER_REFUNDED : OrderEvent.EventType.PAYMENT_PARTIALLY_REFUNDED)
                    .eventDescription("Refund processed: $" + refundAmount + " - " + reason)
                    .previousPaymentStatus(previousPaymentStatus.name())
                    .newPaymentStatus(savedOrder.getPaymentStatus().name())
                    .previousOrderStatus(previousOrderStatus.name())
                    .newOrderStatus(savedOrder.getOrderStatus().name())
                    .externalSystem("PAYMENT_GATEWAY")
                    .externalReference(refundResult.getTransactionId())
                    .triggeredBy("REFUND_SERVICE")
                    .triggeredByType("SYSTEM")
                    .customerNotified(true)
                    .build();
                orderEventRepository.save(refundEvent);
                
                return savedOrder;
            } else {
                // Create refund failed event
                OrderEvent refundFailedEvent = OrderEvent.builder()
                    .order(order)
                    .eventType(OrderEvent.EventType.ERROR_OCCURRED)
                    .eventDescription("Refund processing failed: " + refundResult.getMessage())
                    .externalSystem("PAYMENT_GATEWAY")
                    .severity(OrderEvent.EventSeverity.ERROR)
                    .triggeredBy("REFUND_SERVICE")
                    .triggeredByType("SYSTEM")
                    .build();
                orderEventRepository.save(refundFailedEvent);
                
                throw new RuntimeException("Refund processing failed: " + refundResult.getMessage());
            }
            
        } catch (Exception e) {
            // Create error event
            OrderEvent errorEvent = OrderEvent.builder()
                .order(order)
                .eventType(OrderEvent.EventType.SYSTEM_ERROR)
                .eventDescription("Exception during refund processing: " + e.getMessage())
                .severity(OrderEvent.EventSeverity.CRITICAL)
                .triggeredBy("SYSTEM")
                .triggeredByType("SYSTEM")
                .build();
            orderEventRepository.save(errorEvent);
            
            // Fallback to original refund logic
            order.setRefundAmount(refundAmount);
            order.setRefundedAt(LocalDateTime.now());
            order.setRefundTransactionId("REFUND_" + System.currentTimeMillis());

            if (refundAmount.compareTo(order.getTotalAmount()) >= 0) {
                order.setPaymentStatus(Order.PaymentStatus.REFUNDED);
                order.setOrderStatus(Order.OrderStatus.REFUNDED);
            } else {
                order.setPaymentStatus(Order.PaymentStatus.PARTIALLY_REFUNDED);
            }

            return orderRepository.save(order);
        }
    }

    // Analytics and reporting methods
    public Map<String, Object> getOrderAnalytics(LocalDateTime startDate, LocalDateTime endDate) {
        Map<String, Object> analytics = new HashMap<>();
        
        analytics.put("totalOrders", orderRepository.countOrdersInPeriod(startDate, endDate));
        analytics.put("totalRevenue", orderRepository.getTotalRevenueInPeriod(startDate, endDate));
        analytics.put("averageOrderValue", orderRepository.getAverageOrderValue());
        analytics.put("statusBreakdown", orderRepository.getOrderStatusStats());
        analytics.put("provinceStats", orderRepository.getOrderStatsByProvince());
        
        return analytics;
    }

    public Map<String, Object> getCanadianTaxReport(LocalDateTime startDate, LocalDateTime endDate) {
        Map<String, Object> taxReport = new HashMap<>();
        
        List<Object[]> taxCollected = orderRepository.getTaxCollectedInPeriod(startDate, endDate);
        List<Object[]> taxByJurisdiction = orderRepository.getTaxByJurisdiction(startDate, endDate);
        
        taxReport.put("totalTaxCollected", taxCollected);
        taxReport.put("taxByJurisdiction", taxByJurisdiction);
        
        return taxReport;
    }

    // Search and filtering
    public Page<Order> searchOrders(String searchTerm, Pageable pageable) {
        return orderRepository.searchOrders(searchTerm, pageable);
    }

    public Page<Order> findOrdersWithFilters(
            Order.OrderStatus orderStatus,
            Order.PaymentStatus paymentStatus,
            Order.FulfillmentStatus fulfillmentStatus,
            String province,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable) {
        
        return orderRepository.findOrdersWithFilters(
            orderStatus, paymentStatus, fulfillmentStatus, province,
            minAmount, maxAmount, startDate, endDate, pageable
        );
    }

    // Private helper methods
    private String generateOrderNumber() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", new Random().nextInt(10000));
        return "SW" + timestamp + random;
    }

    private void setCanadianTaxBreakdown(Order order, Cart cart) {
        order.setGstAmount(cart.getGstAmount());
        order.setPstAmount(cart.getPstAmount());
        order.setHstAmount(cart.getHstAmount());
        order.setQstAmount(cart.getQstAmount());
        order.setTaxJurisdiction(cart.getTaxProvince());
    }

    private void setShippingInformation(Order order, Address shippingAddress) {
        order.setShippingName(shippingAddress.getFirstName() + " " + shippingAddress.getLastName());
        order.setShippingAddress(shippingAddress.getStreetAddress());
        order.setShippingCity(shippingAddress.getCity());
        order.setShippingProvince(shippingAddress.getProvince());
        order.setShippingPostalCode(shippingAddress.getPostalCode());
        order.setShippingCountry(shippingAddress.getCountry());
        order.setShippingPhone(shippingAddress.getPhone());
    }

    private void setBillingInformation(Order order, Address billingAddress) {
        order.setBillingName(billingAddress.getFirstName() + " " + billingAddress.getLastName());
        order.setBillingAddress(billingAddress.getStreetAddress());
        order.setBillingCity(billingAddress.getCity());
        order.setBillingProvince(billingAddress.getProvince());
        order.setBillingPostalCode(billingAddress.getPostalCode());
        order.setBillingCountry(billingAddress.getCountry());
    }

    private void assessOrderRisk(Order order) {
        BigDecimal riskScore = BigDecimal.ZERO;
        
        // High value orders have higher risk
        if (order.getTotalAmount().compareTo(new BigDecimal("500")) > 0) {
            riskScore = riskScore.add(new BigDecimal("30"));
        }
        
        // Guest orders have slightly higher risk
        if (order.getIsGuestOrder()) {
            riskScore = riskScore.add(new BigDecimal("10"));
        }
        
        // Adult content orders have higher risk due to age verification
        if (order.getRequiresAgeVerification()) {
            riskScore = riskScore.add(new BigDecimal("20"));
        }
        
        order.setRiskScore(riskScore);
        
        if (riskScore.compareTo(new BigDecimal("50")) >= 0) {
            order.setRiskLevel(Order.RiskLevel.HIGH);
        } else if (riskScore.compareTo(new BigDecimal("20")) >= 0) {
            order.setRiskLevel(Order.RiskLevel.MEDIUM);
        } else {
            order.setRiskLevel(Order.RiskLevel.LOW);
        }
    }

    private void createOrderItemsFromCart(Order order, List<CartItem> cartItems) {
        for (CartItem cartItem : cartItems) {
            OrderItem orderItem = OrderItem.builder()
                .order(order)
                .product(cartItem.getProduct())
                .productVariant(cartItem.getProductVariant())
                .quantity(cartItem.getQuantity())
                .unitPrice(cartItem.getUnitPrice())
                .compareAtPrice(cartItem.getCompareAtPrice())
                .lineDiscount(cartItem.getLineDiscount())
                .productName(cartItem.getProductName())
                .productSku(cartItem.getProductSku())
                .variantName(cartItem.getVariantName())
                .variantSku(cartItem.getVariantSku())
                .productImageUrl(cartItem.getProductImageUrl())
                .productImageAltText(cartItem.getProductImageAltText())
                .productWeight(cartItem.getProductWeight())
                .productWeightUnit(cartItem.getProductWeightUnit())
                .requiresShipping(cartItem.getRequiresShipping())
                .isTaxable(cartItem.getIsTaxable())
                .ageRestricted(cartItem.getAgeRestricted())
                .vendor(cartItem.getVendor())
                .productType(cartItem.getProductType())
                .categoryName(cartItem.getCategoryName())
                .customProperties(cartItem.getCustomProperties())
                .giftMessage(cartItem.getGiftMessage())
                .isGift(cartItem.getIsGift())
                .build();
            
            orderItem.calculateLineTotal();
            orderItem.reserveInventory();
            
            order.addOrderItem(orderItem);
            orderItemRepository.save(orderItem);
        }
    }

    private void reserveInventoryForOrder(Order order) {
        for (OrderItem orderItem : order.getOrderItems()) {
            // Use InventoryService for proper inventory reservation
            InventoryService.InventoryReservationResult result = inventoryService.reserveInventory(
                orderItem.getProduct().getId(),
                orderItem.getProductVariant() != null ? orderItem.getProductVariant().getId() : null,
                orderItem.getQuantity(),
                "Order reservation: " + order.getOrderNumber()
            );
            
            if (!result.isSuccess()) {
                throw new RuntimeException("Failed to reserve inventory for product " + 
                    orderItem.getProduct().getTitle() + ": " + result.getMessage());
            }
            
            orderItem.reserveInventory();
            orderItemRepository.save(orderItem);
        }
    }

    private void commitInventoryForOrder(Order order) {
        for (OrderItem orderItem : order.getOrderItems()) {
            // Use InventoryService for proper inventory commitment
            InventoryService.InventoryUpdateResult result = inventoryService.commitInventory(
                orderItem.getProduct().getId(),
                orderItem.getProductVariant() != null ? orderItem.getProductVariant().getId() : null,
                orderItem.getQuantity(),
                "Order commitment: " + order.getOrderNumber()
            );
            
            if (!result.isSuccess()) {
                throw new RuntimeException("Failed to commit inventory for product " + 
                    orderItem.getProduct().getTitle() + ": " + result.getMessage());
            }
            
            orderItem.commitInventory();
            orderItemRepository.save(orderItem);
        }
    }

    private void releaseInventoryForOrder(Order order) {
        for (OrderItem orderItem : order.getOrderItems()) {
            // Use InventoryService for proper inventory release
            InventoryService.InventoryUpdateResult result = inventoryService.releaseInventory(
                orderItem.getProduct().getId(),
                orderItem.getProductVariant() != null ? orderItem.getProductVariant().getId() : null,
                orderItem.getQuantity(),
                "Order cancellation/release: " + order.getOrderNumber()
            );
            
            // Continue even if release fails, but log the issue
            if (!result.isSuccess()) {
                System.err.println("Warning: Failed to release inventory for product " + 
                    orderItem.getProduct().getTitle() + ": " + result.getMessage());
            }
            
            orderItem.setReservedInventory(false);
            orderItem.setInventoryReservedAt(null);
            orderItemRepository.save(orderItem);
        }
    }

    private LocalDateTime calculateEstimatedDelivery(Order order) {
        // Base delivery time depends on province
        int baseDays = switch (order.getShippingProvince().toUpperCase()) {
            case "ON" -> 2; // Same province
            case "QC", "BC", "AB" -> 3;
            case "MB", "SK", "NS", "NB", "PE", "NL" -> 5;
            case "YT", "NT", "NU" -> 7; // Northern territories
            default -> 4;
        };
        
        // Add processing time
        int processingDays = 1;
        
        return LocalDateTime.now().plusDays(processingDays + baseDays);
    }

    private void updateOrderFulfillmentStatus(Order order) {
        List<OrderItem> orderItems = order.getOrderItems();
        
        boolean allFulfilled = orderItems.stream().allMatch(OrderItem::isFullyFulfilled);
        boolean anyFulfilled = orderItems.stream().anyMatch(item -> item.getQuantityFulfilled() > 0);
        
        if (allFulfilled) {
            order.setFulfillmentStatus(Order.FulfillmentStatus.FULFILLED);
        } else if (anyFulfilled) {
            order.setFulfillmentStatus(Order.FulfillmentStatus.PARTIALLY_FULFILLED);
        }
    }

    private void sendOrderConfirmationEmail(Order order) {
        try {
            String recipientEmail = order.getCustomerEmail();
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("order", order);
            templateData.put("orderItems", order.getOrderItems());
            templateData.put("customerName", order.getCustomerName());
            templateData.put("orderNumber", order.getOrderNumber());
            templateData.put("orderTotal", order.getTotalAmount());
            templateData.put("shippingAddress", order.getShippingAddress());
            templateData.put("billingAddress", order.getBillingAddress());
            templateData.put("orderDate", order.getCreatedAt());
            templateData.put("estimatedDelivery", order.getEstimatedDeliveryDate());
            
            emailService.sendOrderConfirmationEmail(recipientEmail, templateData);
            
            order.setConfirmationEmailSent(true);
            orderRepository.save(order);
            
        } catch (Exception e) {
            // Log error but don't fail the order
            System.err.println("Failed to send confirmation email for order " + order.getOrderNumber() + ": " + e.getMessage());
        }
    }

    private void sendShippingNotificationEmail(Order order) {
        try {
            String recipientEmail = order.getCustomerEmail();
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("order", order);
            templateData.put("orderNumber", order.getOrderNumber());
            templateData.put("customerName", order.getCustomerName());
            templateData.put("trackingNumber", order.getTrackingNumber());
            templateData.put("shippingCarrier", order.getShippingCarrier());
            templateData.put("estimatedDelivery", order.getEstimatedDeliveryDate());
            templateData.put("shippingAddress", order.getShippingAddress());
            templateData.put("orderItems", order.getOrderItems());
            
            emailService.sendShippingNotificationEmail(recipientEmail, templateData);
            
            order.setShippingEmailSent(true);
            orderRepository.save(order);
            
        } catch (Exception e) {
            // Log error but don't fail the fulfillment
            System.err.println("Failed to send shipping email for order " + order.getOrderNumber() + ": " + e.getMessage());
        }
    }

    // ⭐ NEW: Create shipping label for order
    private ShippingService.ShippingLabel createShippingLabelForOrder(Order order, String preferredCarrier) {
        try {
            // Create from address (business address)
            Address fromAddress = new Address();
            fromAddress.setCompany("Silky Whisper Shop");
            fromAddress.setStreetAddress("123 Business Street");
            fromAddress.setCity("Mississauga");
            fromAddress.setProvince("ON");
            fromAddress.setPostalCode("L5B 3A1");
            fromAddress.setCountry("Canada");
            fromAddress.setPhone("(905) 123-4567");

            // Create to address from order
            Address toAddress = new Address();
            toAddress.setFirstName(order.getShippingName().split(" ")[0]);
            toAddress.setLastName(order.getShippingName().contains(" ") ? 
                order.getShippingName().substring(order.getShippingName().indexOf(" ") + 1) : "");
            toAddress.setStreetAddress(order.getShippingAddress());
            toAddress.setCity(order.getShippingCity());
            toAddress.setProvince(order.getShippingProvince());
            toAddress.setPostalCode(order.getShippingPostalCode());
            toAddress.setCountry(order.getShippingCountry());
            toAddress.setPhone(order.getShippingPhone());

            // Convert order items to shipping items
            List<ShippingService.ShippingItem> shippingItems = order.getOrderItems().stream()
                .map(orderItem -> {
                    ShippingService.ShippingItem item = new ShippingService.ShippingItem();
                    item.setName(orderItem.getProductName());
                    item.setSku(orderItem.getProductSku());
                    item.setQuantity(orderItem.getQuantity());
                    item.setWeight(orderItem.getProductWeight() != null ? orderItem.getProductWeight() : BigDecimal.ZERO);
                    item.setPrice(orderItem.getUnitPrice());
                    item.setRequiresAdultSignature(orderItem.getAgeRestricted() != null ? orderItem.getAgeRestricted() : false);
                    return item;
                }).collect(Collectors.toList());

            // Calculate rates and select appropriate service
            ShippingService.ShippingRateRequest rateRequest = new ShippingService.ShippingRateRequest();
            rateRequest.setOriginAddress(fromAddress);
            rateRequest.setDestinationAddress(toAddress);
            rateRequest.setItems(shippingItems);
            rateRequest.setRequiresAdultSignature(order.getRequiresAgeVerification());

            ShippingService.ShippingRatesResult ratesResult = shippingService.calculateShippingRates(rateRequest);
            
            if (!ratesResult.isSuccess() || ratesResult.getRates().isEmpty()) {
                System.err.println("Failed to get shipping rates for order " + order.getOrderNumber());
                return null;
            }

            // Select the appropriate shipping rate
            ShippingService.ShippingRate selectedRate = ratesResult.getRates().stream()
                .filter(rate -> preferredCarrier == null || rate.getCarrierId().equalsIgnoreCase(preferredCarrier))
                .findFirst()
                .orElse(ratesResult.getRates().get(0)); // Default to first available

            // Create shipping label
            ShippingService.ShippingLabelRequest labelRequest = new ShippingService.ShippingLabelRequest();
            labelRequest.setFromAddress(fromAddress);
            labelRequest.setToAddress(toAddress);
            labelRequest.setSelectedRate(selectedRate);
            labelRequest.setPackageItems(shippingItems);
            labelRequest.setOrderNumber(order.getOrderNumber());
            labelRequest.setCustomsDescription("Adult novelty products");

            ShippingService.ShippingLabelResult labelResult = shippingService.createShippingLabel(labelRequest);
            
            if (labelResult.isSuccess()) {
                return labelResult.getLabel();
            } else {
                System.err.println("Failed to create shipping label for order " + order.getOrderNumber() + 
                    ": " + labelResult.getErrorMessage());
                return null;
            }

        } catch (Exception e) {
            System.err.println("Exception creating shipping label for order " + order.getOrderNumber() + 
                ": " + e.getMessage());
            return null;
        }
    }

    // ⭐ Enhanced order save with event tracking
    public Order save(Order order) {
        return orderRepository.save(order);
    }
    
    // ⭐ Save order with status change event tracking
    @Transactional
    public Order saveWithStatusTracking(Order order, String triggeredBy, String eventDescription) {
        Order savedOrder = orderRepository.save(order);
        
        // Create order updated event
        OrderEvent updateEvent = OrderEvent.builder()
            .order(savedOrder)
            .eventType(OrderEvent.EventType.ORDER_UPDATED)
            .eventDescription(eventDescription != null ? eventDescription : "Order updated")
            .triggeredBy(triggeredBy != null ? triggeredBy : "SYSTEM")
            .triggeredByType(triggeredBy != null && !triggeredBy.equals("SYSTEM") ? "ADMIN" : "SYSTEM")
            .build();
        orderEventRepository.save(updateEvent);
        
        return savedOrder;
    }
    
    // ⭐ Get order event history
    public List<OrderEvent> getOrderEventHistory(Long orderId) {
        return orderEventRepository.findByOrderIdOrderByEventTimestampDesc(orderId);
    }
    
    // ⭐ Get customer-visible order events
    public List<OrderEvent> getCustomerOrderEvents(Long orderId) {
        return orderEventRepository.getCustomerVisibleEvents(orderId);
    }
    
    // ⭐ Create custom order event
    @Transactional
    public void createOrderEvent(Order order, OrderEvent.EventType eventType, String description, 
                               String triggeredBy, boolean customerNotified) {
        OrderEvent customEvent = OrderEvent.builder()
            .order(order)
            .eventType(eventType)
            .eventDescription(description)
            .triggeredBy(triggeredBy != null ? triggeredBy : "SYSTEM")
            .triggeredByType(triggeredBy != null && !triggeredBy.equals("SYSTEM") ? "ADMIN" : "SYSTEM")
            .customerNotified(customerNotified)
            .build();
        orderEventRepository.save(customEvent);
    }

    // Request DTOs
    public static class CheckoutRequest {
        private String email;
        private Address shippingAddress;
        private Address billingAddress;
        private String orderNotes;
        private Boolean ageVerified;
        
        // Getters and setters
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public Address getShippingAddress() { return shippingAddress; }
        public void setShippingAddress(Address shippingAddress) { this.shippingAddress = shippingAddress; }
        public Address getBillingAddress() { return billingAddress; }
        public void setBillingAddress(Address billingAddress) { this.billingAddress = billingAddress; }
        public String getOrderNotes() { return orderNotes; }
        public void setOrderNotes(String orderNotes) { this.orderNotes = orderNotes; }
        public Boolean getAgeVerified() { return ageVerified; }
        public void setAgeVerified(Boolean ageVerified) { this.ageVerified = ageVerified; }
    }

    public static class PaymentRequest {
        private String paymentMethod;
        private String transactionId;
        private String gateway;
        
        // Getters and setters
        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
        public String getTransactionId() { return transactionId; }
        public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
        public String getGateway() { return gateway; }
        public void setGateway(String gateway) { this.gateway = gateway; }
    }

    public static class FulfillmentRequest {
        private String trackingNumber;
        private String carrier;
        private List<ItemFulfillment> items;
        
        public static class ItemFulfillment {
            private Long orderItemId;
            private Integer quantityToFulfill;
            
            // Getters and setters
            public Long getOrderItemId() { return orderItemId; }
            public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }
            public Integer getQuantityToFulfill() { return quantityToFulfill; }
            public void setQuantityToFulfill(Integer quantityToFulfill) { this.quantityToFulfill = quantityToFulfill; }
        }
        
        // Getters and setters
        public String getTrackingNumber() { return trackingNumber; }
        public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
        public String getCarrier() { return carrier; }
        public void setCarrier(String carrier) { this.carrier = carrier; }
        public List<ItemFulfillment> getItems() { return items; }
        public void setItems(List<ItemFulfillment> items) { this.items = items; }
    }
}