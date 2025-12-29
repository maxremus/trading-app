package com.tradingapp.tradingapp.services.impl;

import com.tradingapp.tradingapp.entities.*;
import com.tradingapp.tradingapp.invoice.InvoiceClient;
import com.tradingapp.tradingapp.invoice.dto.InvoiceDTO;
import com.tradingapp.tradingapp.invoice.dto.InvoiceItemDTO;
import com.tradingapp.tradingapp.repositories.*;
import com.tradingapp.tradingapp.services.CompanyProfileService;
import com.tradingapp.tradingapp.services.OrderService;
import com.tradingapp.tradingapp.web.dto.OrderDTO;
import com.tradingapp.tradingapp.web.dto.OrderItemDTO;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final InvoiceClient invoiceClient;
    private final CompanyProfileService companyProfileService;

    @Autowired
    public OrderServiceImpl(OrderRepository orderRepository, ProductRepository productRepository, CustomerRepository customerRepository, OrderItemRepository orderItemRepository, UserRepository userRepository, InvoiceClient invoiceClient, CompanyProfileService companyProfileService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.invoiceClient = invoiceClient;
        this.companyProfileService = companyProfileService;
    }

    @Override
    public List<Order> getAllOrders() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication.getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_ADMIN"))) {
            log.info("The admin '{}' views all orders", authentication.getName());
            return orderRepository.findAllByOrderByCreatedOnDesc();
        }

        String username = authentication.getName();
        log.info("User '{}' reviews his orders", username);
        return orderRepository.findByCreatedBy_UsernameOrderByCreatedOnDesc(username);
    }

    @Override
    public Order findById(UUID id) {

        log.info("Search for an order with ID: {}", id);
        return orderRepository.findById(id).orElseThrow(() -> {
            log.warn("Order with ID {} not found!", id);
            return new RuntimeException("Order not found!");
        });
    }

    @Transactional
    @Override
    public Order saveOrder(OrderDTO orderDTO) {

        log.info("Create a new order for a customer ID: {}", orderDTO.getCustomerId());

        Customer customer = customerRepository.findById(orderDTO.getCustomerId())
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        var sellerProfile = orderDTO.isGenerateInvoice()
                ? companyProfileService.requireProfile()
                : null;

        Order order = new Order();
        order.setCustomer(customer);
        order.setCreatedBy(currentUser);
        order.setCreatedOn(LocalDateTime.now());
        order.setItems(new ArrayList<>());

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemDTO itemDto : orderDTO.getItems()) {
            Product product = productRepository.findById(itemDto.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            if (product.getQuantity() < itemDto.getQuantity()) {
                throw new IllegalArgumentException("Insufficient availability for product: " + product.getName());
            }

            product.setQuantity(product.getQuantity() - itemDto.getQuantity());
            productRepository.save(product);

            OrderItem orderItem = new OrderItem();
            orderItem.setProduct(product);
            orderItem.setQuantity(itemDto.getQuantity());
            orderItem.setPrice(product.getPrice());
            orderItem.setTotal(product.getPrice().multiply(BigDecimal.valueOf(itemDto.getQuantity())));
            orderItem.setOrder(order);

            order.getItems().add(orderItem);
            total = total.add(orderItem.getTotal());
        }

        order.setTotalPrice(total);
        Order savedOrder = orderRepository.save(order);

        //  Ако клиентът е избрал "Издай фактура"
        if (orderDTO.isGenerateInvoice()) {
            try {
                InvoiceDTO invoiceRequest = InvoiceDTO.builder()
                        .orderId(savedOrder.getId())
                        .customerName(savedOrder.getCustomer().getName())
                        .eik(savedOrder.getCustomer().getEik())
                        .customerAddress(savedOrder.getCustomer().getAddress())
                        .customerVatNumber(savedOrder.getCustomer().getVatNumber())
                        .sellerName(sellerProfile.getCompanyName())
                        .sellerBulstat(sellerProfile.getBulstat())
                        .sellerVatNumber(sellerProfile.getVatNumber())
                        .sellerAddress(sellerProfile.getAddress())
                        .totalAmount(savedOrder.getTotalPrice())
                        .items(savedOrder.getItems().stream()
                                .map(oi -> InvoiceItemDTO.builder()
                                        .description(oi.getProduct().getName())
                                        .quantity(oi.getQuantity())
                                        .unitPrice(oi.getPrice())
                                        .lineTotal(oi.getTotal())
                                        .build())
                                .toList())
                        .build();

                InvoiceDTO invoiceResponse = invoiceClient.createInvoice(invoiceRequest);

                if (invoiceResponse != null && invoiceResponse.getId() != null) {
                    savedOrder.setInvoiceId(invoiceResponse.getId());
                    orderRepository.save(savedOrder);
                    log.info("Invoice created successfully: ID={} for order {}", invoiceResponse.getId(), savedOrder.getId());
                } else {
                    log.warn("invoice-service returned an empty response or ID=null for an order {}", savedOrder.getId());
                }

            } catch (Exception ex) {
                if (ex instanceof IllegalStateException) {
                    throw (IllegalStateException) ex;
                }
                log.error("Error creating invoice: {}", ex.getMessage());
            }
        }

        return savedOrder;
    }

    @Override
    public void deleteOrder(UUID id) {

        log.info("Delete an order with ID: {}", id);
        orderRepository.deleteById(id);
        log.info("Order successfully deleted.");
    }

    @Transactional
    @Override
    public Order updateOrder(UUID id, OrderDTO orderDTO) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // 1) Пълно връщане на всички наличности от старите продукти
        for (OrderItem oldItem : order.getItems()) {
            Product product = oldItem.getProduct();
            product.setQuantity(product.getQuantity() + oldItem.getQuantity());
            productRepository.save(product);
        }

        // 2) Изчистваме старите елементи
        order.getItems().clear();
        BigDecimal total = BigDecimal.ZERO;

        // 3) Добавяме новите продукти и намаляваме наличностите
        for (OrderItemDTO itemDto : orderDTO.getItems()) {
            Product product = productRepository.findById(itemDto.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            if (product.getQuantity() < itemDto.getQuantity()) {
                throw new IllegalArgumentException(
                        "Insufficient availability for product: " + product.getName());
            }

            product.setQuantity(product.getQuantity() - itemDto.getQuantity());
            productRepository.save(product);

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(itemDto.getQuantity());
            orderItem.setPrice(product.getPrice());
            orderItem.setTotal(product.getPrice().multiply(BigDecimal.valueOf(itemDto.getQuantity())));

            order.getItems().add(orderItem);
            total = total.add(orderItem.getTotal());
        }

        order.setTotalPrice(total);
        order.setCreatedOn(LocalDateTime.now());

        return orderRepository.save(order);
    }

    @Override
    public OrderDTO getOrderAsDto(UUID id) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        OrderDTO dto = new OrderDTO();
        dto.setId(order.getId());
        dto.setCustomerId(order.getCustomer().getId());

        List<OrderItemDTO> items = new ArrayList<>();
        order.getItems().forEach(i -> {
            OrderItemDTO itemDto = new OrderItemDTO();
            itemDto.setProductId(i.getProduct().getId());
            itemDto.setQuantity(i.getQuantity());
            items.add(itemDto);
        });

        dto.setItems(items);

        return dto;
    }

    @Override
    public Order createInvoiceForOrder(UUID orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // Проверка дали вече има фактура
        if (order.getInvoiceId() != null) {
            log.info("Order {} already has invoice {}", orderId, order.getInvoiceId());
            return order;
        }

        try {
            var seller = companyProfileService.requireProfile();

            InvoiceDTO invoiceRequest = InvoiceDTO.builder()
                    .orderId(order.getId())
                    .customerName(order.getCustomer().getName())
                    .eik(order.getCustomer().getEik())
                    .customerAddress(order.getCustomer().getAddress())
                    .customerVatNumber(order.getCustomer().getVatNumber())
                    .sellerName(seller.getCompanyName())
                    .sellerBulstat(seller.getBulstat())
                    .sellerVatNumber(seller.getVatNumber())
                    .sellerAddress(seller.getAddress())
                    .totalAmount(order.getTotalPrice())
                    .items(order.getItems().stream()
                            .map(oi -> InvoiceItemDTO.builder()
                                    .description(oi.getProduct().getName())
                                    .quantity(oi.getQuantity())
                                    .unitPrice(oi.getPrice())
                                    .lineTotal(oi.getTotal())
                                    .build())
                            .toList())
                    .build();

            InvoiceDTO invoiceResponse = invoiceClient.createInvoice(invoiceRequest);

            if (invoiceResponse != null && invoiceResponse.getId() != null) {
                order.setInvoiceId(invoiceResponse.getId());
                Order updatedOrder = orderRepository.save(order);
                log.info("Invoice created via separate method: ID={} for order {}",
                        invoiceResponse.getId(), orderId);
                return updatedOrder;
            } else {
                log.warn("invoice-service returned empty response for order {}", orderId);
                return order;
            }

        } catch (IllegalStateException ex) {
            log.error("Missing seller data when creating invoice for order {}: {}", orderId, ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            log.error("Error creating invoice for order {}: {}", orderId, ex.getMessage());
            throw new RuntimeException("Failed to create invoice: " + ex.getMessage());
        }
    }
}
