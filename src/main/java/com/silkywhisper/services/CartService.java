package com.silkywhisper.services;

import com.silkywhisper.models.*;
import com.silkywhisper.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Cart Service for Silky Whisper Shop
 * Handles shopping cart operations with Canadian tax integration
 * Supports age verification requirements for adult products
 */
@Service
@Transactional
public class CartService {

    @Autowired
    private CartRepository cartRepository;
    
    @Autowired
    private CartItemRepository cartItemRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private CouponRepository couponRepository;
    
    @Autowired
    private TaxService taxService;
    
    @Autowired
    private CouponService couponService;
    
    @Autowired
    private ShippingService shippingService;

    // ⭐ CORE FEATURE: Get or create cart for user
    public Cart getOrCreateCart(Long userId) {
        Optional<Cart> existingCart = cartRepository.findActiveCartByUserId(userId);
        
        if (existingCart.isPresent()) {
            Cart cart = existingCart.get();
            refreshCartPricing(cart);
            return cart;
        }
        
        // Create new cart
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
            
        Cart cart = Cart.builder()
            .user(user)
            .isActive(true)
            .isGuestCart(false)
            .currency("CAD")
            .expiresAt(LocalDateTime.now().plusDays(30)) // User carts expire in 30 days
            .ageVerificationRequired(false)
            .ageVerified(false)
            .build();
            
        return cartRepository.save(cart);
    }

    // Get or create guest cart
    public Cart getOrCreateGuestCart(String sessionId) {
        Optional<Cart> existingCart = cartRepository.findActiveCartBySessionId(sessionId);
        
        if (existingCart.isPresent()) {
            Cart cart = existingCart.get();
            refreshCartPricing(cart);
            return cart;
        }
        
        // Create new guest cart
        Cart cart = Cart.builder()
            .sessionId(sessionId)
            .isActive(true)
            .isGuestCart(true)
            .currency("CAD")
            .expiresAt(LocalDateTime.now().plusDays(1)) // Guest carts expire in 24 hours
            .ageVerificationRequired(false)
            .ageVerified(false)
            .build();
            
        return cartRepository.save(cart);
    }

    // ⭐ Add product to cart
    public CartItem addToCart(Long userId, Long productId, Integer quantity, Map<String, String> customizations) {
        Cart cart = getOrCreateCart(userId);
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        // Validate product availability
        if (!product.isAvailableForPurchase()) {
            throw new RuntimeException("Product is not available");
        }
        
        // Check stock
        if (!product.isInStock() || (product.getStockQuantity() != null && product.getStockQuantity() < quantity)) {
            throw new RuntimeException("Insufficient stock. Available: " + product.getStockQuantity());
        }
        
        // Age verification check
        if (product.getAgeRestricted()) {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
            
            if (!user.getIsAgeVerified()) {
                throw new RuntimeException("Age verification required for this product");
            }
            
            cart.setAgeVerificationRequired(true);
        }
        
        // Check if item already exists in cart
        Optional<CartItem> existingItem = cartItemRepository.findByCartIdAndProductId(cart.getId(), productId);
        
        if (existingItem.isPresent()) {
            // Update existing item
            CartItem item = existingItem.get();
            item.updateQuantity(item.getQuantity() + quantity);
            
            cartItemRepository.save(item);
            cart.recalculateTotals();
            return item;
        } else {
            // Create new cart item
            CartItem item = CartItem.builder()
                .cart(cart)
                .product(product)
                .productName(product.getName())
                .productSku(product.getSku())
                .unitPrice(product.getPrice())
                .compareAtPrice(product.getCompareAtPrice())
                .quantity(quantity)
                .productWeight(product.getWeight())
                .productWeightUnit(product.getWeightUnit())
                .requiresShipping(product.getRequiresShipping())
                .isTaxable(product.getIsTaxable())
                .ageRestricted(product.getAgeRestricted())
                .isAvailable(true)
                .vendor(product.getVendor())
                .productType(product.getProductType())
                .productImageUrl(product.getFeaturedImageUrl())
                .productImageAltText(product.getFeaturedImageAltText())
                .build();
                
            // Set category if available
            if (product.getCategory() != null) {
                item.setCategoryName(product.getCategory().getName());
            }
                
            item.calculateLineTotal();
            CartItem savedItem = cartItemRepository.save(item);
            
            cart.addCartItem(savedItem);
            cartRepository.save(cart);
            return savedItem;
        }
    }

    // Update cart item quantity
    public CartItem updateCartItemQuantity(Long userId, Long cartItemId, Integer newQuantity) {
        CartItem item = cartItemRepository.findById(cartItemId)
            .orElseThrow(() -> new RuntimeException("Cart item not found"));
        
        Cart cart = item.getCart();
        if (!cart.getUserId().equals(userId)) {
            throw new RuntimeException("Cart item does not belong to user");
        }
        
        if (newQuantity <= 0) {
            return removeFromCart(userId, cartItemId);
        }
        
        // Check stock
        Product product = productRepository.findById(item.getProductId())
            .orElseThrow(() -> new RuntimeException("Product not found"));
            
        if (product.getStockQuantity() != null && product.getStockQuantity() < newQuantity) {
            throw new RuntimeException("Insufficient stock. Available: " + product.getStockQuantity());
        }
        
        item.setQuantity(newQuantity);
        item.calculateTotals();
        
        CartItem savedItem = cartItemRepository.save(item);
        updateCartTotals(cart);
        
        return savedItem;
    }

    // Remove item from cart
    public CartItem removeFromCart(Long userId, Long cartItemId) {
        CartItem item = cartItemRepository.findById(cartItemId)
            .orElseThrow(() -> new RuntimeException("Cart item not found"));
        
        Cart cart = item.getCart();
        if (!cart.getUserId().equals(userId)) {
            throw new RuntimeException("Cart item does not belong to user");
        }
        
        cartItemRepository.delete(item);
        updateCartTotals(cart);
        
        return item;
    }

    // Clear entire cart
    public void clearCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        cartItemRepository.deleteByCartId(cart.getId());
        
        cart.setSubtotal(BigDecimal.ZERO);
        cart.setTaxAmount(BigDecimal.ZERO);
        cart.setShippingAmount(BigDecimal.ZERO);
        cart.setDiscountAmount(BigDecimal.ZERO);
        cart.setTotal(BigDecimal.ZERO);
        cart.setItemCount(0);
        cart.setCouponCode(null);
        cart.setCouponDiscount(BigDecimal.ZERO);
        
        cartRepository.save(cart);
    }

    // ⭐ CORE FEATURE: Apply coupon with validation
    public Cart applyCoupon(Long userId, String couponCode) {
        Cart cart = getOrCreateCart(userId);
        
        // Remove existing coupon first
        if (cart.getCouponCode() != null) {
            removeCoupon(userId);
            cart = getOrCreateCart(userId); // Refresh cart
        }
        
        // Validate coupon
        Optional<Coupon> couponOpt = couponService.validateCouponForUser(
            couponCode, userId, getUserCouponUsageCount(userId, couponCode)
        );
        
        if (couponOpt.isEmpty()) {
            throw new RuntimeException("Invalid or expired coupon code");
        }
        
        Coupon coupon = couponOpt.get();
        
        // Check minimum order amount
        if (coupon.getMinOrderAmount() != null && 
            cart.getSubtotal().compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new RuntimeException("Minimum order amount of $" + coupon.getMinOrderAmount() + " required");
        }
        
        // Apply coupon discount
        BigDecimal discount = coupon.calculateDiscount(cart.getSubtotal());
        
        cart.setCouponCode(couponCode);
        cart.setCouponDiscount(discount);
        cart.setDiscountAmount(cart.getDiscountAmount().add(discount));
        
        updateCartTotals(cart);
        return cart;
    }

    // Remove coupon
    public Cart removeCoupon(Long userId) {
        Cart cart = getOrCreateCart(userId);
        
        if (cart.getCouponCode() != null) {
            cart.setDiscountAmount(cart.getDiscountAmount().subtract(cart.getCouponDiscount()));
            cart.setCouponCode(null);
            cart.setCouponDiscount(BigDecimal.ZERO);
            
            updateCartTotals(cart);
        }
        
        return cart;
    }

    // ⭐ CORE FEATURE: Calculate shipping with Canadian addresses
    public Cart calculateShipping(Long userId, Address shippingAddress) {
        Cart cart = getOrCreateCart(userId);
        
        BigDecimal shippingCost = calculateShippingCost(cart, shippingAddress);
        
        cart.setShippingAmount(shippingCost);
        cart.setShippingAddress(shippingAddress);
        
        // Update tax calculation with shipping address
        if (shippingAddress != null && shippingAddress.getProvince() != null) {
            cart.setTaxProvince(shippingAddress.getProvince());
        }
        
        updateCartTotals(cart);
        return cart;
    }

    // ⭐ CORE FEATURE: Calculate Canadian taxes by province
    private void updateCartTotals(Cart cart) {
        List<CartItem> items = cartItemRepository.findByCartId(cart.getId());
        
        // Calculate subtotal
        BigDecimal subtotal = items.stream()
            .map(CartItem::getSubtotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // Calculate item count
        int itemCount = items.stream()
            .mapToInt(CartItem::getQuantity)
            .sum();
        
        cart.setSubtotal(subtotal);
        cart.setItemCount(itemCount);
        
        // Calculate taxes based on shipping province
        BigDecimal taxableAmount = subtotal.subtract(cart.getDiscountAmount());
        if (cart.getShippingAmount() != null) {
            taxableAmount = taxableAmount.add(cart.getShippingAmount());
        }
        
        BigDecimal taxAmount = BigDecimal.ZERO;
        if (cart.getTaxProvince() != null && taxableAmount.compareTo(BigDecimal.ZERO) > 0) {
            taxAmount = taxService.calculateTotalTax(taxableAmount, cart.getTaxProvince());
        }
        
        cart.setTaxAmount(taxAmount);
        
        // Calculate final total
        BigDecimal total = subtotal
            .add(cart.getShippingAmount() != null ? cart.getShippingAmount() : BigDecimal.ZERO)
            .add(taxAmount)
            .subtract(cart.getDiscountAmount() != null ? cart.getDiscountAmount() : BigDecimal.ZERO);
        
        cart.setTotal(total.max(BigDecimal.ZERO));
        cart.setLastUpdated(LocalDateTime.now());
        
        // Check if cart requires age verification
        boolean requiresAgeVerification = items.stream()
            .anyMatch(CartItem::getRequiresAgeVerification);
        cart.setRequiresAgeVerification(requiresAgeVerification);
        
        cartRepository.save(cart);
    }

    // Calculate shipping cost based on cart and address
    private BigDecimal calculateShippingCost(Cart cart, Address address) {
        if (address == null) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal subtotal = cart.getSubtotal();
        String province = address.getProvince();
        
        // Free shipping thresholds
        BigDecimal freeShippingThreshold = getFreeShippingThreshold(province);
        if (subtotal.compareTo(freeShippingThreshold) >= 0) {
            return BigDecimal.ZERO;
        }
        
        // Calculate shipping based on province and weight/size
        return calculateShippingByProvince(cart, province);
    }
    
    private BigDecimal getFreeShippingThreshold(String province) {
        // Different thresholds for different provinces
        return switch (province.toUpperCase()) {
            case "ON", "QC" -> new BigDecimal("75.00"); // Lower threshold for major provinces
            case "BC", "AB" -> new BigDecimal("100.00");
            default -> new BigDecimal("125.00"); // Higher for remote provinces
        };
    }
    
    private BigDecimal calculateShippingByProvince(Cart cart, String province) {
        // Base shipping rates by province
        BigDecimal baseRate = switch (province.toUpperCase()) {
            case "ON" -> new BigDecimal("9.99");
            case "QC" -> new BigDecimal("12.99");
            case "BC", "AB" -> new BigDecimal("14.99");
            case "MB", "SK" -> new BigDecimal("16.99");
            case "NS", "NB", "PE", "NL" -> new BigDecimal("18.99");
            case "YT", "NT", "NU" -> new BigDecimal("24.99"); // Northern territories
            default -> new BigDecimal("15.99");
        };
        
        // Additional charges for heavy/large items
        List<CartItem> items = cartItemRepository.findByCartId(cart.getId());
        int totalItems = items.stream().mapToInt(CartItem::getQuantity).sum();
        
        if (totalItems > 3) {
            baseRate = baseRate.add(new BigDecimal("5.00")); // Additional handling
        }
        
        return baseRate;
    }

    // Get cart summary for checkout
    public Map<String, Object> getCartSummary(Long userId) {
        Cart cart = getOrCreateCart(userId);
        List<CartItem> items = cartItemRepository.findByCartId(cart.getId());
        
        Map<String, Object> summary = new HashMap<>();
        summary.put("cart", cart);
        summary.put("items", items);
        summary.put("itemCount", cart.getItemCount());
        summary.put("subtotal", cart.getSubtotal());
        summary.put("shippingAmount", cart.getShippingAmount());
        summary.put("taxAmount", cart.getTaxAmount());
        summary.put("discountAmount", cart.getDiscountAmount());
        summary.put("total", cart.getTotal());
        summary.put("requiresAgeVerification", cart.getRequiresAgeVerification());
        summary.put("currency", cart.getCurrency());
        
        // Tax breakdown
        if (cart.getTaxProvince() != null) {
            Map<String, Object> taxBreakdown = taxService.getTaxBreakdown(
                cart.getSubtotal().add(cart.getShippingAmount() != null ? cart.getShippingAmount() : BigDecimal.ZERO)
                    .subtract(cart.getDiscountAmount() != null ? cart.getDiscountAmount() : BigDecimal.ZERO),
                cart.getTaxProvince()
            );
            summary.put("taxBreakdown", taxBreakdown);
        }
        
        return summary;
    }

    // Validate cart for checkout
    public Map<String, Object> validateCartForCheckout(Long userId) {
        Cart cart = getOrCreateCart(userId);
        List<CartItem> items = cartItemRepository.findByCartId(cart.getId());
        
        Map<String, Object> validation = new HashMap<>();
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        
        // Check if cart is empty
        if (items.isEmpty()) {
            errors.add("Cart is empty");
        }
        
        // Check product availability and stock
        for (CartItem item : items) {
            Product product = productRepository.findById(item.getProductId()).orElse(null);
            if (product == null) {
                errors.add("Product '" + item.getProductName() + "' is no longer available");
                continue;
            }
            
            if (!product.getIsActive() || !product.getIsAvailable()) {
                errors.add("Product '" + product.getName() + "' is no longer available");
            }
            
            if (product.getStockQuantity() != null && product.getStockQuantity() < item.getQuantity()) {
                if (product.getStockQuantity() == 0) {
                    errors.add("Product '" + product.getName() + "' is out of stock");
                } else {
                    warnings.add("Only " + product.getStockQuantity() + " units of '" + 
                               product.getName() + "' available (requested: " + item.getQuantity() + ")");
                }
            }
            
            // Check if price has changed
            if (item.getUnitPrice().compareTo(product.getCurrentPrice()) != 0) {
                warnings.add("Price of '" + product.getName() + "' has changed from $" + 
                           item.getUnitPrice() + " to $" + product.getCurrentPrice());
            }
        }
        
        // Age verification check
        if (cart.getRequiresAgeVerification()) {
            User user = userRepository.findById(userId).orElse(null);
            if (user == null || !user.getIsAgeVerified()) {
                errors.add("Age verification is required for items in your cart");
            }
        }
        
        // Check minimum order amount
        BigDecimal minimumOrder = new BigDecimal("25.00");
        if (cart.getSubtotal().compareTo(minimumOrder) < 0) {
            errors.add("Minimum order amount is $" + minimumOrder);
        }
        
        // Check coupon validity
        if (cart.getCouponCode() != null) {
            try {
                couponService.validateCouponForUser(
                    cart.getCouponCode(), userId, getUserCouponUsageCount(userId, cart.getCouponCode())
                );
            } catch (Exception e) {
                errors.add("Coupon '" + cart.getCouponCode() + "' is no longer valid");
            }
        }
        
        validation.put("isValid", errors.isEmpty());
        validation.put("errors", errors);
        validation.put("warnings", warnings);
        validation.put("canProceedToCheckout", errors.isEmpty());
        
        return validation;
    }

    // Refresh cart pricing (update prices from products)
    public Cart refreshCartPricing(Cart cart) {
        List<CartItem> items = cartItemRepository.findByCartId(cart.getId());
        boolean pricesChanged = false;
        
        for (CartItem item : items) {
            Product product = productRepository.findById(item.getProductId()).orElse(null);
            if (product != null) {
                if (item.getUnitPrice().compareTo(product.getCurrentPrice()) != 0) {
                    item.setUnitPrice(product.getCurrentPrice());
                    item.calculateTotals();
                    cartItemRepository.save(item);
                    pricesChanged = true;
                }
            }
        }
        
        if (pricesChanged) {
            updateCartTotals(cart);
        }
        
        return cart;
    }

    // Merge guest cart with user cart
    public Cart mergeGuestCart(String guestCartToken, Long userId) {
        // Find guest cart
        Optional<Cart> guestCartOpt = cartRepository.findByGuestTokenAndStatus(guestCartToken, Cart.CartStatus.ACTIVE);
        if (guestCartOpt.isEmpty()) {
            return getOrCreateCart(userId);
        }
        
        Cart guestCart = guestCartOpt.get();
        Cart userCart = getOrCreateCart(userId);
        
        // Merge items from guest cart to user cart
        List<CartItem> guestItems = cartItemRepository.findByCartId(guestCart.getId());
        
        for (CartItem guestItem : guestItems) {
            try {
                addToCart(userId, guestItem.getProductId(), guestItem.getQuantity(), guestItem.getCustomizations());
            } catch (Exception e) {
                // Skip items that can't be added (out of stock, etc.)
            }
        }
        
        // Delete guest cart
        cartItemRepository.deleteByCartId(guestCart.getId());
        cartRepository.delete(guestCart);
        
        return getOrCreateCart(userId);
    }

    // Save cart for later / wishlist functionality
    public Cart saveForLater(Long userId, Long cartItemId) {
        CartItem item = cartItemRepository.findById(cartItemId)
            .orElseThrow(() -> new RuntimeException("Cart item not found"));
        
        Cart cart = item.getCart();
        if (!cart.getUserId().equals(userId)) {
            throw new RuntimeException("Cart item does not belong to user");
        }
        
        // Move to saved items (change status)
        item.setSavedForLater(true);
        cartItemRepository.save(item);
        
        updateCartTotals(cart);
        return cart;
    }

    // Move saved item back to cart
    public Cart moveToCart(Long userId, Long cartItemId) {
        CartItem item = cartItemRepository.findById(cartItemId)
            .orElseThrow(() -> new RuntimeException("Cart item not found"));
        
        Cart cart = item.getCart();
        if (!cart.getUserId().equals(userId)) {
            throw new RuntimeException("Cart item does not belong to user");
        }
        
        item.setSavedForLater(false);
        cartItemRepository.save(item);
        
        updateCartTotals(cart);
        return cart;
    }

    // Get saved items
    public List<CartItem> getSavedItems(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return cartItemRepository.findByCartIdAndSavedForLaterTrue(cart.getId());
    }

    // Utility methods
    private int getUserCouponUsageCount(Long userId, String couponCode) {
        // In a full implementation, check order history for coupon usage
        return 0;
    }

    // Estimate delivery date
    public LocalDateTime estimateDeliveryDate(Cart cart) {
        if (cart.getShippingAddress() == null) {
            return null;
        }
        
        String province = cart.getShippingAddress().getProvince();
        int businessDays = switch (province.toUpperCase()) {
            case "ON" -> 2; // Same province, faster delivery
            case "QC", "BC", "AB" -> 3;
            case "MB", "SK", "NS", "NB", "PE", "NL" -> 5;
            case "YT", "NT", "NU" -> 7; // Northern territories take longer
            default -> 4;
        };
        
        return LocalDateTime.now().plusDays(businessDays);
    }

    // Get cart items
    public List<CartItem> getCartItems(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return cartItemRepository.findByCartIdAndSavedForLaterFalse(cart.getId());
    }

    // Convert cart to order (called during checkout)
    public void markCartAsOrdered(Long userId, String orderNumber) {
        Cart cart = getOrCreateCart(userId);
        cart.setStatus(Cart.CartStatus.ORDERED);
        cart.setOrderNumber(orderNumber);
        cart.setOrderedAt(LocalDateTime.now());
        
        cartRepository.save(cart);
    }

    // ⭐ NEW: Calculate shipping rates for cart
    public ShippingService.ShippingRatesResult calculateShippingRates(Long userId, Address destinationAddress) {
        try {
            Cart cart = getOrCreateCart(userId);
            List<CartItem> items = cartItemRepository.findByCartIdAndSavedForLaterFalse(cart.getId());
            
            if (items.isEmpty()) {
                return ShippingService.ShippingRatesResult.failed("Cart is empty");
            }
            
            // Convert cart items to shipping items
            List<ShippingService.ShippingItem> shippingItems = items.stream().map(cartItem -> {
                ShippingService.ShippingItem shippingItem = new ShippingService.ShippingItem();
                shippingItem.setName(cartItem.getProductName());
                shippingItem.setSku(cartItem.getProductSku());
                shippingItem.setQuantity(cartItem.getQuantity());
                shippingItem.setWeight(cartItem.getProductWeight() != null ? cartItem.getProductWeight() : BigDecimal.ZERO);
                shippingItem.setPrice(cartItem.getUnitPrice());
                shippingItem.setRequiresAdultSignature(cartItem.getAgeRestricted() != null ? cartItem.getAgeRestricted() : false);
                return shippingItem;
            }).collect(Collectors.toList());
            
            // Create shipping rate request
            ShippingService.ShippingRateRequest request = new ShippingService.ShippingRateRequest();
            request.setDestinationAddress(destinationAddress);
            request.setItems(shippingItems);
            request.setRequiresAdultSignature(cart.getRequiresAgeVerification());
            
            // Calculate rates using shipping service
            return shippingService.calculateShippingRates(request);
            
        } catch (Exception e) {
            return ShippingService.ShippingRatesResult.failed("Failed to calculate shipping rates: " + e.getMessage());
        }
    }

    // ⭐ NEW: Apply selected shipping rate to cart
    public Cart applyShippingRate(Long userId, ShippingService.ShippingRate selectedRate) {
        Cart cart = getOrCreateCart(userId);
        
        cart.setShippingAmount(selectedRate.getPrice());
        cart.setShippingMethod(selectedRate.getServiceName());
        cart.setShippingCarrier(selectedRate.getCarrierName());
        
        updateCartTotals(cart);
        
        return cartRepository.save(cart);
    }

    // ⭐ NEW: Get cart with shipping options
    public Map<String, Object> getCartWithShippingOptions(Long userId, Address shippingAddress) {
        Map<String, Object> cartSummary = getCartSummary(userId);
        
        if (shippingAddress != null) {
            // Calculate shipping rates for the address
            ShippingService.ShippingRatesResult shippingResult = calculateShippingRates(userId, shippingAddress);
            
            if (shippingResult.isSuccess()) {
                cartSummary.put("shippingRates", shippingResult.getRates());
                cartSummary.put("shippingAvailable", true);
            } else {
                cartSummary.put("shippingError", shippingResult.getErrorMessage());
                cartSummary.put("shippingAvailable", false);
            }
        } else {
            cartSummary.put("shippingAvailable", false);
            cartSummary.put("shippingMessage", "Please provide shipping address");
        }
        
        return cartSummary;
    }
}