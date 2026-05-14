package com.jsp.ecommerce.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import com.jsp.ecommerce.dto.UserDto;
import com.jsp.ecommerce.entity.Orders;
import com.jsp.ecommerce.repository.OrderRepository;
import com.jsp.ecommerce.service.CustomerService;
import com.jsp.ecommerce.service.InvoiceService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/customer")
public class CustomerController {

    @Autowired CustomerService customerService;
    @Autowired InvoiceService invoiceService;
    @Autowired OrderRepository orderRepository;

    @GetMapping("/register")
    public String loadRegister(UserDto userDto, Model model) { return customerService.register(userDto, model); }

    @PostMapping("/register")
    public String register(@Valid UserDto userDto, BindingResult result, HttpSession session) { return customerService.register(userDto, result, session); }

    @GetMapping("/otp")
    public String loadOtp() { return "customer-otp.html"; }

    @PostMapping("/otp")
    public String submitOtp(@RequestParam("otp") int otp, HttpSession session) { return customerService.sumbitOtp(otp, session); }

    @GetMapping("/home")
    public String loadHome(HttpSession session) { return customerService.loadHome(session); }

    @GetMapping("/products")
    public String viewProducts(HttpSession session, Model model,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String search) {
        return customerService.viewProducts(session, model, category, sort, search);
    }

    @GetMapping("/add-cart/{id}")
    public String addToCart(@PathVariable Long id, HttpSession session) { return customerService.addToCart(id, session); }

    @GetMapping("/cart")
    public String viewCart(HttpSession session, Model model) { return customerService.viewCart(session, model); }

    @GetMapping("/increase/{id}")
    public String increase(@PathVariable Long id, HttpSession session) { return customerService.increaseQuantity(id, session); }

    @GetMapping("/decrease/{id}")
    public String decrease(@PathVariable Long id, HttpSession session) { return customerService.decreaseQuantity(id, session); }

    @GetMapping("/payment")
    public String proceedPayment(HttpSession session, Model model) { return customerService.proceedPayment(session, model); }

    @PostMapping("/payment/{id}")
    public String confirmPayment(@PathVariable Long id, @RequestParam("razorpay_payment_id") String paymentId, HttpSession session) {
        return customerService.confirmPament(id, paymentId, session);
    }

    @GetMapping("/manage-profile")
    public String manageProfile(HttpSession session, Model model) { return customerService.manageProfile(session, model); }

    @PostMapping("/manage-profile")
    public String manageProfile(HttpSession session, @ModelAttribute UserDto dto,
            @RequestParam("address") String address, @RequestParam("mobile") Long mobile) {
        return customerService.manageProfile(session, dto, mobile, address);
    }

    @GetMapping("/order-history")
    public String orderHistory(HttpSession session, Model model) { return customerService.orderHistory(session, model); }

    @GetMapping("/track-orders")
    public String trackOrders(HttpSession session) { return customerService.loadTrackOrder(session); }

    @PostMapping("/track-orders")
    public String trackOrders(@RequestParam Long orderId, HttpSession session, Model model) {
        return customerService.trackOrders(orderId, session, model);
    }

    // ── Feature 8: Invoice PDF Download ──
    @GetMapping("/invoice/{orderId}")
    public ResponseEntity<byte[]> downloadInvoice(@PathVariable Long orderId, HttpSession session) {
        com.jsp.ecommerce.entity.Customer customer = (com.jsp.ecommerce.entity.Customer) session.getAttribute("customer");
        if (customer == null) return ResponseEntity.status(401).build();
        Orders order = orderRepository.findById(orderId).orElse(null);
        if (order == null || !order.getCustomer().getId().equals(customer.getId()))
            return ResponseEntity.status(403).build();
        byte[] pdf = invoiceService.generateInvoice(order);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=TrendVault-Invoice-" + orderId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    // ── Feature 11: Delivery Slot ──
    @PostMapping("/apply-coupon")
    public String applyCoupon(@RequestParam("code") String code, @RequestParam("total") double total, HttpSession session) {
        return customerService.applyCoupon(code, total, session);
    }

    @GetMapping("/delivery-slot/{orderId}")
    public String deliverySlot(@PathVariable Long orderId, HttpSession session, Model model) {
        model.addAttribute("orderId", orderId);
        return customerService.selectDeliverySlot(session, model);
    }

    @PostMapping("/delivery-slot/{orderId}")
    public String saveDeliverySlot(@PathVariable Long orderId,
            @RequestParam String deliveryDate,
            @RequestParam String deliverySlot,
            HttpSession session) {
        return customerService.saveDeliverySlot(orderId, deliveryDate, deliverySlot, session);
    }
}

