package org.roly.personalaccountant.migration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.roly.personalaccountant.utils.PaymentsGenerator;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaVendorAdapter;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

class FlywayMigrationTest {

    private static final String USERNAME = "sa";
    private static final String PASSWORD = "";
    private static final List<String> EXPECTED_CATEGORY_NAMES = List.of(
            "Food", "Media", "Invoice", "Insurance", "Health", "Fuel", "Travel", "Vacation", "Telco", "Fun", "Gift", "Etf",
            "Pay off", "Garden", "House", "Other", "Tobacco", "Clothes", "Mortgage", "Leasing", "Cat", "Electricity", "Credit card");

    @TempDir
    private Path temporaryDirectory;

    @Test
    void shouldMigrateFreshDatabaseThroughLatestVersion() {
        String url = databaseUrl("fresh");
        Flyway flyway = flyway(url, false);
        JdbcTemplate jdbc = jdbcTemplate(url);

        flyway.migrate();
        flyway.validate();
        assertHibernateSchemaValidation(url);

        assertThat(migrationVersions(jdbc)).containsExactly((String) null, "1", "2", "3", "4", "5", "6", "7");
        assertThat(jdbc.queryForList("select name from category order by id", String.class)).containsExactlyElementsOf(EXPECTED_CATEGORY_NAMES);
        assertThat(jdbc.queryForObject("select count(*) from category where archived = false", Integer.class)).isEqualTo(23);
        assertThat(columnType(jdbc, "payment_entity", "category")).isEqualTo("CHARACTER VARYING");
        assertThat(columnType(jdbc, "pending_payment_entity", "category")).isEqualTo("CHARACTER VARYING");
        assertThat(columnType(jdbc, "recurring_payment_template", "category")).isEqualTo("CHARACTER VARYING");
        assertMoneyColumnsAreDecimal(jdbc);
        assertMonthDoneColumnAndDefault(jdbc);
        assertV5Constraint(jdbc);
    }

    @Test
    void shouldBaselineLegacyDatabaseAtV1AndApplyLaterMigrations() {
        String url = databaseUrl("legacy");
        JdbcTemplate jdbc = jdbcTemplate(url);
        createLegacySchema(jdbc);
        insertLegacyRows(jdbc);
        Flyway flyway = flyway(url, true);
        flyway.migrate();
        flyway.validate();
        assertHibernateSchemaValidation(url);

        assertThat(migrationVersions(jdbc)).containsExactly((String) null, "1", "2", "3", "4", "5", "6", "7");
        assertThat(jdbc.queryForObject("select \"type\" from \"flyway_schema_history\" where \"version\" = '1'", String.class)).isEqualTo("BASELINE");
        assertThat(jdbc.queryForObject("select category from payment_entity where id = 100", String.class)).isEqualTo("Food");
        assertThat(jdbc.queryForObject("select amount from payment_entity where id = 100", BigDecimal.class))
                .isEqualByComparingTo("10.13");
        assertThat(jdbc.queryForObject("select category from pending_payment_entity where id = 100", String.class)).isEqualTo("Pay off");
        assertThat(jdbc.queryForObject("select category from recurring_payment_template where id = 100", String.class)).isEqualTo("Credit card");
        assertThat(columnType(jdbc, "payment_entity", "category")).isEqualTo("CHARACTER VARYING");
        assertThat(columnType(jdbc, "pending_payment_entity", "category")).isEqualTo("CHARACTER VARYING");
        assertThat(columnType(jdbc, "recurring_payment_template", "category")).isEqualTo("CHARACTER VARYING");
        assertMoneyColumnsAreDecimal(jdbc);
        assertMonthDoneColumnAndDefault(jdbc);
        assertThat(jdbc.queryForObject("select month_done from monthly_expense_entity where id = 100", Boolean.class)).isFalse();
        assertThat(jdbc.queryForObject("select end_date from monthly_expense_entity where id = 100", LocalDate.class))
                .isEqualTo(LocalDate.of(2025, 6, 26));
        assertThat(jdbc.queryForObject("select count(*) from category", Integer.class)).isEqualTo(23);
        assertV5Constraint(jdbc);
    }

    @Test
    void shouldBackfillMissingEndDatesWithTheSameRuleAsPaymentsGenerator() {
        String url = databaseUrl("backfill");
        JdbcTemplate jdbc = jdbcTemplate(url);
        flyway(url, false, MigrationVersion.fromVersion("6")).migrate();
        List<LocalDate> startDates = LocalDate.of(2024, 1, 1).datesUntil(LocalDate.of(2027, 1, 1)).toList();
        startDates.forEach(start -> jdbc.update("insert into monthly_expense_entity (expense_year, expense_month, start_date) values (?, ?, ?)",
                start.getYear() * 1000 + start.getDayOfYear(), 1, start));

        flyway(url, false).migrate();

        List<Map.Entry<LocalDate, LocalDate>> startAndEnd = jdbc.query("select start_date, end_date from monthly_expense_entity",
                (row, rowNumber) -> Map.entry(row.getObject(1, LocalDate.class), row.getObject(2, LocalDate.class)));
        assertThat(startAndEnd)
                .hasSize(startDates.size())
                .allSatisfy(month -> assertThat(month.getValue()).as("end of month starting " + month.getKey())
                        .isEqualTo(PaymentsGenerator.resolveEndDate(month.getKey(), null)));
    }

    private String databaseUrl(String name) {
        return "jdbc:h2:file:" + temporaryDirectory.resolve(name).toAbsolutePath();
    }

    private Flyway flyway(String url, boolean baselineOnMigrate) {
        return flyway(url, baselineOnMigrate, MigrationVersion.LATEST);
    }

    private Flyway flyway(String url, boolean baselineOnMigrate, MigrationVersion target) {
        return Flyway.configure()
                .dataSource(url, USERNAME, PASSWORD)
                .locations("classpath:db/migration")
                .baselineOnMigrate(baselineOnMigrate)
                .baselineVersion("1")
                .target(target)
                .load();
    }

    private JdbcTemplate jdbcTemplate(String url) {
        return new JdbcTemplate(new DriverManagerDataSource(url, USERNAME, PASSWORD));
    }

    private List<String> migrationVersions(JdbcTemplate jdbc) {
        return jdbc.queryForList("select \"version\" from \"flyway_schema_history\" order by \"installed_rank\"", String.class);
    }

    private String columnType(JdbcTemplate jdbc, String tableName, String columnName) {
        return jdbc.queryForObject("""
                select data_type
                from information_schema.columns
                where table_schema = 'PUBLIC' and table_name = ? and column_name = ?
                """, String.class, tableName.toUpperCase(), columnName.toUpperCase());
    }

    private void assertMonthDoneColumnAndDefault(JdbcTemplate jdbc) {
        assertThat(jdbc.queryForObject("""
                select is_nullable
                from information_schema.columns
                where table_schema = 'PUBLIC' and table_name = 'MONTHLY_EXPENSE_ENTITY' and column_name = 'MONTH_DONE'
                """, String.class)).isEqualTo("NO");
        assertThat(jdbc.queryForObject("""
                select column_default
                from information_schema.columns
                where table_schema = 'PUBLIC' and table_name = 'MONTHLY_EXPENSE_ENTITY' and column_name = 'MONTH_DONE'
                """, String.class)).containsIgnoringCase("false");
        jdbc.update("insert into monthly_expense_entity (expense_year, expense_month) values (?, ?)", 2099, 1);
        assertThat(jdbc.queryForObject("select month_done from monthly_expense_entity where expense_year = 2099", Boolean.class)).isFalse();
    }

    private void assertV5Constraint(JdbcTemplate jdbc) {
        assertThatThrownBy(() -> jdbc.update("insert into saving_entity (name, percentage) values ('Invalid', 101)"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("insert into payment_entity (description, amount) values ('Invalid', -1)"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("insert into payment_entity (description) values ('Missing amount')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void assertMoneyColumnsAreDecimal(JdbcTemplate jdbc) {
        Map<String, String> moneyColumns = Map.of(
                "INCOME_ENTITY", "INCOME_VALUE",
                "PAYMENT_ENTITY", "AMOUNT",
                "PENDING_PAYMENT_ENTITY", "AMOUNT",
                "RECURRING_PAYMENT_TEMPLATE", "DEFAULT_AMOUNT");
        moneyColumns.forEach((table, column) -> assertDecimal19Scale2(jdbc, table, column));
        List.of("FIXED_BUDGET", "LEISURE_BUDGET", "SAVING_BUDGET")
                .forEach(column -> assertDecimal19Scale2(jdbc, "MONTHLY_EXPENSE_ENTITY", column));
    }

    private void assertDecimal19Scale2(JdbcTemplate jdbc, String table, String column) {
        Map<String, Object> metadata = jdbc.queryForMap("""
                select numeric_precision, numeric_scale
                from information_schema.columns
                where table_schema = 'PUBLIC' and table_name = ? and column_name = ?
                """, table, column);
        assertThat(((Number) metadata.get("NUMERIC_PRECISION")).intValue()).as(table + "." + column + " precision").isEqualTo(19);
        assertThat(((Number) metadata.get("NUMERIC_SCALE")).intValue()).as(table + "." + column + " scale").isEqualTo(2);
    }

    private void assertHibernateSchemaValidation(String url) {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, USERNAME, PASSWORD);
        JpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        LocalContainerEntityManagerFactoryBean entityManagerFactory = new LocalContainerEntityManagerFactoryBean();
        entityManagerFactory.setDataSource(dataSource);
        entityManagerFactory.setPackagesToScan("org.roly.personalaccountant.domain.model.entity");
        entityManagerFactory.setJpaVendorAdapter(vendorAdapter);
        Properties properties = new Properties();
        properties.put("hibernate.hbm2ddl.auto", "validate");
        properties.put("hibernate.physical_naming_strategy", "org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy");
        properties.put("hibernate.type.preferred_enum_jdbc_type", "VARCHAR");
        entityManagerFactory.setJpaProperties(properties);

        try {
            entityManagerFactory.afterPropertiesSet();
        } finally {
            entityManagerFactory.destroy();
        }
    }

    private void createLegacySchema(JdbcTemplate jdbc) {
        jdbc.execute("""
                create table monthly_expense_entity (
                    end_date date,
                    expense_month integer,
                    expense_year integer,
                    fixed_budget float(53) default 0 not null,
                    leisure_budget float(53) default 0 not null,
                    saving_budget float(53) default 0 not null,
                    start_date date,
                    id bigint generated by default as identity,
                    expense_name varchar(255),
                    primary key (id),
                    unique (expense_year, expense_month)
                )
                """);
        jdbc.execute("""
                create table income_entity (
                    date date,
                    income_value float(53),
                    id bigint generated by default as identity,
                    monthly_expense_id bigint,
                    source varchar(255),
                    primary key (id)
                )
                """);
        jdbc.execute("""
                create table payment_entity (
                    amount float(53),
                    date date,
                    id bigint generated by default as identity,
                    monthly_expense_id bigint,
                    description varchar(255),
                    category enum('FOOD', 'PAY_OFF', 'CREDIT_CARD'),
                    type varchar(255),
                    primary key (id)
                )
                """);
        jdbc.execute("""
                create table pending_payment_entity (
                    amount float(53) not null,
                    id bigint generated by default as identity,
                    monthly_expense_id bigint,
                    name varchar(255),
                    category enum('FOOD', 'PAY_OFF', 'CREDIT_CARD'),
                    type varchar(255),
                    primary key (id)
                )
                """);
        jdbc.execute("""
                create table recurring_payment_template (
                    default_amount float(53) not null,
                    id bigint generated by default as identity,
                    name varchar(255),
                    category enum('FOOD', 'PAY_OFF', 'CREDIT_CARD'),
                    type varchar(255),
                    primary key (id)
                )
                """);
        jdbc.execute("""
                create table saving_entity (
                    percentage float(53) not null,
                    id bigint generated by default as identity,
                    monthly_expense_id bigint,
                    name varchar(255),
                    primary key (id)
                )
                """);
        jdbc.execute("""
                create table monthly_expense_entity_done_days (
                    done_days date,
                    monthly_expense_entity_id bigint not null
                )
                """);
    }

    private void insertLegacyRows(JdbcTemplate jdbc) {
        jdbc.update(
                "insert into monthly_expense_entity (id, expense_year, expense_month, start_date, end_date, expense_name) values (?, ?, ?, ?, ?, ?)",
                100, 2025, 6, "2025-05-27", "2025-06-26", "June 2025");
        jdbc.update("insert into payment_entity (id, amount, date, monthly_expense_id, description, category, type) values (?, ?, ?, ?, ?, ?, ?)",
                100, 10.126, "2025-06-01", 100, "Lunch", "FOOD", "FIXED");
        jdbc.update("insert into pending_payment_entity (id, amount, monthly_expense_id, name, category, type) values (?, ?, ?, ?, ?, ?)",
                100, 20, 100, "Payment", "PAY_OFF", "FIXED");
        jdbc.update("insert into recurring_payment_template (id, default_amount, name, category, type) values (?, ?, ?, ?, ?)",
                100, 30, "Template", "CREDIT_CARD", "FIXED");
    }
}
