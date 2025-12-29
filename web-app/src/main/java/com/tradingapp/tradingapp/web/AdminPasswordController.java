package com.tradingapp.tradingapp.web;

import com.tradingapp.tradingapp.entities.User;
import com.tradingapp.tradingapp.repositories.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/admin/password")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPasswordController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminPasswordController(UserRepository userRepository,
                                   PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public ModelAndView changePasswordForm() {
        return new ModelAndView("admin-change-password");
    }

    @PostMapping
    public ModelAndView changePassword(
            @RequestParam String oldPassword,
            @RequestParam String newPassword,
            Principal principal,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request) {

        User admin = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("Admin not found"));

        if (!passwordEncoder.matches(oldPassword, admin.getPassword())) {
            redirectAttributes.addFlashAttribute("error", "Грешна стара парола!");
            return new ModelAndView("redirect:/admin/password");
        }

        if (newPassword.length() < 6) {
            redirectAttributes.addFlashAttribute("error", "Новата парола трябва да е поне 6 символа.");
            return new ModelAndView("redirect:/admin/password");
        }

        admin.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(admin);

        // 🔒 Logout след смяна на парола
        request.getSession().invalidate();

        redirectAttributes.addFlashAttribute(
                "success",
                "Паролата е сменена успешно. Моля, влезте отново."
        );

        return new ModelAndView("redirect:/login");
    }
}

