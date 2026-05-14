package com.jsp.ecommerce.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

import com.jsp.ecommerce.dto.OrderStatus;
import com.jsp.ecommerce.dto.Status;
import com.jsp.ecommerce.dto.UserDto;
import com.jsp.ecommerce.entity.Admin;
import com.jsp.ecommerce.entity.Coupon;
import com.jsp.ecommerce.entity.Orders;
import com.jsp.ecommerce.entity.Product;
import com.jsp.ecommerce.helper.AES;
import com.jsp.ecommerce.helper.EmailSender;
import com.jsp.ecommerce.repository.AdminRepository;
import com.jsp.ecommerce.repository.CouponRepository;
import com.jsp.ecommerce.repository.CustomerRepository;
import com.jsp.ecommerce.repository.MerchantRepository;
import com.jsp.ecommerce.repository.OrderRepository;
import com.jsp.ecommerce.repository.ProductRepository;

import jakarta.servlet.http.HttpSession;

@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private EmailSender emailSender;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CouponRepository couponRepository;

    // ── Load Register Page ───────────────────────────────────────
    @Override
    public String register(UserDto userDto, Model model) {
        model.addAttribute("userDto", userDto);
        return "admin-register.html";
    }

    // ── Register Admin ───────────────────────────────────────────
    @Override
    public String register(UserDto userDto, BindingResult result, HttpSession session) {

        if (!userDto.getPassword().equals(userDto.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.confirmPassword",
                    "* Password and Confirm Password not matching");
        }

        if (adminRepository.existsByEmail(userDto.getEmail())
                || customerRepository.existsByEmail(userDto.getEmail())
                || merchantRepository.existsByEmail(userDto.getEmail())) {
            result.rejectValue("email", "error.email", "* Email Already Exists");
        }

        if (result.hasErrors()) {
            return "admin-register.html";
        }

        Admin admin = new Admin();
        admin.setName(userDto.getName());
        admin.setEmail(userDto.getEmail());
        admin.setPassword(AES.encrypt(userDto.getPassword()));
        adminRepository.save(admin);

        session.setAttribute("pass", "Account Created Successfully");
        return "redirect:/";
    }

    // ── OTP (unused for admin but kept for interface compat) ─────
    @Override
    public String sumbitOtp(int otp, HttpSession session) {
        return "redirect:/";
    }

    // ── Load Admin Home ──────────────────────────────────────────
    @Override
    public String loadHome(HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin != null) {
            return "admin-home.html";
        }
        session.setAttribute("fail", "Invalid Session, First Login to Access");
        return "redirect:/login";
    }

    // ── View Products ────────────────────────────────────────────
    @Override
    public String viewProducts(HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        List<Product> products = productRepository.findAll();
        if (products.isEmpty()) {
            session.setAttribute("fail", "No Products Present Yet");
            return "redirect:/admin/home";
        }
        model.addAttribute("products", products);
        return "admin-products.html";
    }

    // ── Approve Product ──────────────────────────────────────────
    @Override
    public String approveProduct(Long id, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        Product product = productRepository.findById(id).orElseThrow();
        product.setStatus(Status.APPROVED);
        productRepository.save(product);
        session.setAttribute("pass", "Product Approved Successfully");
        return "redirect:/admin/products";
    }

    // ── Load Reject Reason Page ──────────────────────────────────
    @Override
    public String rejectProduct(Long id, Model model, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        model.addAttribute("id", id);
        return "reason.html";
    }

    // ── Reject Product ───────────────────────────────────────────
    @Override
    public String rejectProduct(Long id, String reason, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        Product product = productRepository.findById(id).orElseThrow();
        product.setStatus(Status.REJECTED);
        product.setReason(reason);
        productRepository.save(product);
        session.setAttribute("pass", "Product Rejected Successfully");
        return "redirect:/admin/products";
    }

    // ── Load Orders ──────────────────────────────────────────────
    @Override
    public String loadOrders(HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        List<Orders> orders = orderRepository.findAll();
        if (orders.isEmpty()) {
            session.setAttribute("fail", "No Orders Present Yet");
            return "redirect:/admin/home";
        }
        model.addAttribute("orders", orders);
        return "admin-orders.html";
    }

    // ── Update Order Status ──────────────────────────────────────
    @Override
    public String updateStatus(Long orderId, String status, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        Orders order = orderRepository.findById(orderId).orElseThrow();
        order.setOrderStatus(OrderStatus.valueOf(status));
        orderRepository.save(order);
        session.setAttribute("pass", "Order Status Updated Successfully");
        return "redirect:/admin/manage-orders";
    }

    // ── Load Overview ────────────────────────────────────────────
    @Override
    public String loadOverView(HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        int totalOrders    = orderRepository.findAll().size();
        int totalMerchants = merchantRepository.findAll().size();
        int totalCustomers = customerRepository.findAll().size();
        int totalProducts  = productRepository.findAll().size();
        double totalRevenue = orderRepository.findAll().stream()
                .filter(o -> o.getOrderStatus() == OrderStatus.DELIVERED)
                .mapToDouble(Orders::getTotalAmount)
                .sum();
        model.addAttribute("totalOrders",    totalOrders);
        model.addAttribute("totalMerchants", totalMerchants);
        model.addAttribute("totalCustomers", totalCustomers);
        model.addAttribute("totalProducts",  totalProducts);
        model.addAttribute("totalRevenue",   totalRevenue);
        return "admin-overview.html";
    }

    // ── COUPON MANAGEMENT ────────────────────────────────────────

    @Override
    public String loadCoupons(HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        model.addAttribute("coupons", couponRepository.findAll());
        return "admin-coupons.html";
    }

    @Override
    public String createCoupon(String code, Double discountPercent, Double minOrderAmount,
                               Integer usageLimit, String expiryDate, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            session.setAttribute("fail", "Coupon code already exists");
            return "redirect:/admin/coupons";
        }
        Coupon coupon = new Coupon();
        coupon.setCode(code.toUpperCase().trim());
        coupon.setDiscountPercent(discountPercent);
        coupon.setMinOrderAmount(minOrderAmount);
        coupon.setUsageLimit(usageLimit);
        coupon.setUsedCount(0);
        coupon.setExpiryDate(LocalDate.parse(expiryDate));
        coupon.setActive(true);
        couponRepository.save(coupon);
        session.setAttribute("pass", "Coupon \"" + coupon.getCode() + "\" created successfully");
        return "redirect:/admin/coupons";
    }

    @Override
    public String deleteCoupon(Long id, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        couponRepository.deleteById(id);
        session.setAttribute("pass", "Coupon deleted successfully");
        return "redirect:/admin/coupons";
    }

    @Override
    public String toggleCoupon(Long id, HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            session.setAttribute("fail", "Invalid Session, First Login to Access");
            return "redirect:/login";
        }
        Coupon coupon = couponRepository.findById(id).orElseThrow();
        coupon.setActive(!coupon.getActive());
        couponRepository.save(coupon);
        session.setAttribute("pass", "Coupon " + (coupon.getActive() ? "activated" : "deactivated") + " successfully");
        return "redirect:/admin/coupons";
    }
}