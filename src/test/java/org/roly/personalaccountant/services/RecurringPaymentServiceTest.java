package org.roly.personalaccountant.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.DAILY;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.FIXED;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.LEISURE;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.SAVING;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.roly.personalaccountant.domain.model.entity.RecurringPaymentTemplate;
import org.roly.personalaccountant.domain.model.services.RecurringPaymentService;
import org.roly.personalaccountant.domain.repository.RecurringPaymentTemplateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class RecurringPaymentServiceTest {

    @Autowired
    private RecurringPaymentService service;

    @Autowired
    private RecurringPaymentTemplateRepository repository;

    @AfterEach
    void cleanUp() {
        repository.deleteAll();
    }

    @Test
    void shouldAlwaysExposeFixedSavingLeisureTabsInOrder() {
        assertThat(service.getTemplatesByType()).containsOnlyKeys(FIXED, SAVING, LEISURE);
        assertThat(service.getTemplatesByType().keySet()).containsExactly(FIXED, SAVING, LEISURE);
        assertThat(service.getTemplatesByType().values()).allMatch(List::isEmpty);
    }

    @Test
    void shouldGroupTemplatesByType() {
        service.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED);
        service.addTemplate("Phone", BigDecimal.valueOf(30), "Telco", FIXED);
        service.addTemplate("ETF", BigDecimal.valueOf(200), "Etf", SAVING);

        var byType = service.getTemplatesByType();

        assertThat(byType.get(FIXED)).extracting(RecurringPaymentTemplate::getName).containsExactlyInAnyOrder("Rent", "Phone");
        assertThat(byType.get(SAVING)).extracting(RecurringPaymentTemplate::getName).containsExactly("ETF");
        assertThat(byType.get(LEISURE)).isEmpty();
    }

    @Test
    void shouldAddDailyTabOnlyWhenDailyTemplatesExist() {
        repository.save(new RecurringPaymentTemplate("Lunch", BigDecimal.valueOf(10), "Food", DAILY));

        assertThat(service.getTemplatesByType().keySet()).containsExactly(FIXED, SAVING, LEISURE, DAILY);
        assertThat(service.getTemplatesByType().get(DAILY)).extracting(RecurringPaymentTemplate::getName).containsExactly("Lunch");
    }

    @Test
    void shouldExcludeDailyTemplatesFromPullableTemplates() {
        repository.save(new RecurringPaymentTemplate("Lunch", BigDecimal.valueOf(10), "Food", DAILY));
        service.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED);

        assertThat(service.getPullableTemplates()).extracting(RecurringPaymentTemplate::getName).containsExactly("Rent");
        assertThat(service.getPullableTemplatesByType().keySet()).containsExactly(FIXED, SAVING, LEISURE);
    }

    @Test
    void shouldRejectCreatingDailyTemplate() {
        assertThatThrownBy(() -> service.addTemplate("Lunch", BigDecimal.valueOf(10), "Food", DAILY)).isInstanceOf(IllegalArgumentException.class);
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void shouldRejectSwitchingTemplateToDaily() {
        Long id = service.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED).getId();

        assertThatThrownBy(() -> service.editTemplate(id, "Rent", BigDecimal.valueOf(900), "House", DAILY)).isInstanceOf(
                IllegalArgumentException.class);
        assertThat(repository.findById(id)).get().extracting(RecurringPaymentTemplate::getType).isEqualTo(FIXED);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-1", "-0.01"})
    void shouldRejectCreatingTemplateWithInvalidAmount(BigDecimal amount) {
        assertThatThrownBy(() -> service.addTemplate("Rent", amount, "House", FIXED)).isInstanceOf(IllegalArgumentException.class);
        assertThat(repository.findAll()).isEmpty();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-1", "-0.01"})
    void shouldRejectEditingTemplateToInvalidAmount(BigDecimal amount) {
        Long id = service.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED).getId();

        assertThatThrownBy(() -> service.editTemplate(id, "Rent", amount, "House", FIXED)).isInstanceOf(IllegalArgumentException.class);
        assertThat(repository.findById(id)).get().extracting(RecurringPaymentTemplate::getDefaultAmount, BIG_DECIMAL)
                .isEqualByComparingTo(BigDecimal.valueOf(900));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectCreatingTemplateWithBlankName(String name) {
        assertThatThrownBy(() -> service.addTemplate(name, BigDecimal.valueOf(900), "House", FIXED)).isInstanceOf(IllegalArgumentException.class);
        assertThat(repository.findAll()).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectEditingTemplateToBlankCategoryAndKeepPrevious(String category) {
        Long id = service.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED).getId();

        assertThatThrownBy(() -> service.editTemplate(id, "Rent", BigDecimal.valueOf(900), category, FIXED)).isInstanceOf(
                IllegalArgumentException.class);
        assertThat(repository.findById(id)).get().extracting(RecurringPaymentTemplate::getCategory).isEqualTo("House");
    }

    @Test
    void shouldRejectEditingTemplateNameLongerThan255Characters() {
        Long id = service.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED).getId();
        String name = "a".repeat(256);

        assertThatThrownBy(() -> service.editTemplate(id, name, BigDecimal.valueOf(900), "House", FIXED)).isInstanceOf(
                IllegalArgumentException.class);
        assertThat(repository.findById(id)).get().extracting(RecurringPaymentTemplate::getName).isEqualTo("Rent");
    }

    @Test
    void shouldAllowEditingExistingDailyTemplateWithoutChangingType() {
        Long id = repository.save(new RecurringPaymentTemplate("Lunch", BigDecimal.valueOf(10), "Food", DAILY)).getId();

        service.editTemplate(id, "Lunch", BigDecimal.valueOf(12), "Food", DAILY);

        assertThat(repository.findById(id)).get().extracting(RecurringPaymentTemplate::getDefaultAmount, BIG_DECIMAL)
                .isEqualByComparingTo(BigDecimal.valueOf(12));
    }

    @Test
    void shouldAddTemplateAndListAllFields() {
        RecurringPaymentTemplate template = service.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED);

        assertThat(service.getAllTemplates()).singleElement().satisfies(stored -> {
            assertThat(stored.getId()).isEqualTo(template.getId());
            assertThat(stored.getName()).isEqualTo("Rent");
            assertThat(stored.getDefaultAmount()).isEqualByComparingTo(BigDecimal.valueOf(900));
            assertThat(stored.getCategory()).isEqualTo("House");
            assertThat(stored.getType()).isEqualTo(FIXED);
        });
    }

    @Test
    void shouldEditTemplateFields() {
        Long id = service.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED).getId();

        service.editTemplate(id, "Mortgage", BigDecimal.valueOf(950), "Home", FIXED);

        assertThat(service.getAllTemplates()).singleElement().satisfies(stored -> {
            assertThat(stored.getName()).isEqualTo("Mortgage");
            assertThat(stored.getDefaultAmount()).isEqualByComparingTo(BigDecimal.valueOf(950));
            assertThat(stored.getCategory()).isEqualTo("Home");
            assertThat(stored.getType()).isEqualTo(FIXED);
        });
    }

    @Test
    void shouldRejectEditingUnknownTemplate() {
        assertThatThrownBy(() -> service.editTemplate(999_999L, "Rent", BigDecimal.valueOf(900), "House", FIXED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Template not found");
        assertThat(service.getAllTemplates()).isEmpty();
    }

    @Test
    void shouldDeleteTemplate() {
        Long id = service.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED).getId();

        service.deleteTemplate(id);

        assertThat(service.getAllTemplates()).isEmpty();
    }
}
