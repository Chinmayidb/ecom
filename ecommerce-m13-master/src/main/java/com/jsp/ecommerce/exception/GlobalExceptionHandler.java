package com.jsp.ecommerce.exception;

import java.util.NoSuchElementException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 404 — static resource or page not found
    @ExceptionHandler(NoResourceFoundException.class)
    public String handleNotFound() {
        return "404";
    }

    // Thrown by .orElseThrow() when an entity ID doesn't exist in DB
    @ExceptionHandler(NoSuchElementException.class)
    public String handleNotFound(NoSuchElementException ex,
                                 HttpServletRequest request,
                                 Model model) {
        log.warn("Entity not found for request [{}]: {}", request.getRequestURI(), ex.getMessage());
        model.addAttribute("error", "The requested item could not be found.");
        return "404";
    }

    // Handles illegal arguments (e.g. bad sort field in product listing)
    @ExceptionHandler(IllegalArgumentException.class)
    public String handleBadRequest(IllegalArgumentException ex,
                                   HttpServletRequest request,
                                   Model model) {
        log.warn("Bad argument for request [{}]: {}", request.getRequestURI(), ex.getMessage());
        model.addAttribute("error", "Invalid request. Please check your input.");
        return "400";
    }

    // Catch-all — prevents raw Spring error page from reaching users
    @ExceptionHandler(Exception.class)
    public String handleGeneral(Exception ex,
                                HttpServletRequest request,
                                Model model) {
        log.error("Unhandled exception for request [{}]", request.getRequestURI(), ex);
        model.addAttribute("error", "Something went wrong. Please try again later.");
        return "500";
    }
}