package com.tradingapp.tradingapp.web;

import com.tradingapp.tradingapp.services.CompanyProfileService;
import com.tradingapp.tradingapp.web.dto.CompanyProfileDto;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/settings/company")
public class CompanyProfileController {

    private final CompanyProfileService companyProfileService;

    public CompanyProfileController(CompanyProfileService companyProfileService) {
        this.companyProfileService = companyProfileService;
    }

    @GetMapping
    public ModelAndView showSettings() {
        ModelAndView mv = new ModelAndView("company-settings");
        CompanyProfileDto dto = companyProfileService.getProfile()
                .orElse(CompanyProfileDto.builder().build());
        mv.addObject("company", dto);
        return mv;
    }

    @PostMapping
    public ModelAndView saveSettings(@Valid @ModelAttribute("company") CompanyProfileDto dto,
                                     BindingResult result,
                                     RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            ModelAndView mv = new ModelAndView("company-settings");
            mv.addObject("company", dto);
            return mv;
        }

        companyProfileService.saveProfile(dto);
        redirectAttributes.addFlashAttribute("success", true);
        return new ModelAndView("redirect:/settings/company");
    }
}

