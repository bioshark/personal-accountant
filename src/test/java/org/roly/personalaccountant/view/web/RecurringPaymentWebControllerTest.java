package org.roly.personalaccountant.view.web;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;
import org.roly.personalaccountant.domain.model.entity.RecurringPaymentTemplate;
import org.roly.personalaccountant.domain.model.services.CategoryService;
import org.roly.personalaccountant.domain.model.services.RecurringPaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RecurringPaymentWebController.class)
class RecurringPaymentWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecurringPaymentService recurringPaymentService;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void shouldPopulateRecurringTemplateModel() throws Exception {
        List<RecurringPaymentTemplate> templates = List.of(new RecurringPaymentTemplate("Rent", BigDecimal.valueOf(900), "House", PaymentType.FIXED));
        Map<PaymentType, List<RecurringPaymentTemplate>> templatesByType = Map.of(PaymentType.FIXED, templates);
        List<PaymentType> templateTypes = List.of(PaymentType.FIXED, PaymentType.SAVING, PaymentType.LEISURE);
        List<String> categories = List.of("Food", "House");
        when(recurringPaymentService.getAllTemplates()).thenReturn(templates);
        when(recurringPaymentService.getTemplatesByType()).thenReturn(templatesByType);
        when(recurringPaymentService.getTemplateTypes()).thenReturn(templateTypes);
        when(categoryService.listActive()).thenReturn(categories);

        mockMvc.perform(get("/recurring"))
                .andExpect(status().isOk())
                .andExpect(view().name("recurring"))
                .andExpect(model().attribute("templates", templates))
                .andExpect(model().attribute("templatesByType", templatesByType))
                .andExpect(model().attribute("templateTypes", templateTypes))
                .andExpect(model().attribute("categories", categories));

        verify(categoryService).listActive();
    }

    @Test
    void shouldAddRecurringTemplateAndRememberCategory() throws Exception {
        mockMvc.perform(post("/recurring/add")
                        .param("name", "Rent")
                        .param("defaultAmount", "900")
                        .param("category", "House")
                        .param("type", "FIXED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/recurring"));

        verify(recurringPaymentService).addTemplate("Rent", BigDecimal.valueOf(900), "House", PaymentType.FIXED);
        verify(categoryService).addIfAbsent("House");
    }

    @Test
    void shouldEditRecurringTemplateAndRememberCategory() throws Exception {
        mockMvc.perform(post("/recurring/edit/7")
                        .param("name", "Rent")
                        .param("defaultAmount", "950")
                        .param("category", "House")
                        .param("type", "FIXED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/recurring"));

        verify(recurringPaymentService).editTemplate(7L, "Rent", BigDecimal.valueOf(950), "House", PaymentType.FIXED);
        verify(categoryService).addIfAbsent("House");
    }

    @Test
    void shouldFlashErrorWhenAddingInvalidRecurringTemplate() throws Exception {
        when(recurringPaymentService.addTemplate("Rent", BigDecimal.valueOf(900), "House", PaymentType.FIXED))
                .thenThrow(new IllegalArgumentException("invalid template"));

        mockMvc.perform(post("/recurring/add")
                        .param("name", "Rent")
                        .param("defaultAmount", "900")
                        .param("category", "House")
                        .param("type", "FIXED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/recurring"))
                .andExpect(flash().attribute("error", "invalid template"));

        verify(categoryService, never()).addIfAbsent("House");
    }

    @Test
    void shouldFlashErrorWhenEditingInvalidRecurringTemplate() throws Exception {
        when(recurringPaymentService.editTemplate(7L, "Rent", BigDecimal.valueOf(950), "House", PaymentType.FIXED))
                .thenThrow(new IllegalArgumentException("invalid template"));

        mockMvc.perform(post("/recurring/edit/7")
                        .param("name", "Rent")
                        .param("defaultAmount", "950")
                        .param("category", "House")
                        .param("type", "FIXED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/recurring"))
                .andExpect(flash().attribute("error", "invalid template"));

        verify(categoryService, never()).addIfAbsent("House");
    }
}
