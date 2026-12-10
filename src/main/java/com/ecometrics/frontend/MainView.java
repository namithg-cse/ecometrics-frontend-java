package com.ecometrics.frontend;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.theme.Theme;
import org.springframework.beans.factory.annotation.Value;

import java.util.LinkedHashMap;
import java.util.Map;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

@Route("")
@Theme("ecometrics")
public class MainView extends VerticalLayout {
    private final ApiClient api;
    private final NumberField kwh = number("Electricity", "kWh / month");
    private final NumberField car = number("Car travel", "km / month");
    private final NumberField bike = number("Motorbike travel", "km / month");
    private final NumberField bus = number("Bus travel", "km / month");
    private final NumberField rail = number("Train travel", "km / month");
    private final NumberField flight = number("Flights", "km / month");
    private final NumberField lpg = number("LPG", "kg / month");
    private final NumberField waste = number("Household waste", "kg / month");
    private final ComboBox<String> diet = new ComboBox<>("Diet pattern");
    private final Div result = new Div();
    private final Div benchmarks = new Div();
    private final Div history = new Div();
    private final DatePicker month = new DatePicker("Assessment month");
    private String cookieHeader = "";
    private Map<String, Object> lastInput;

    public MainView(ApiClient api, @Value("${ecometrics.login-url}") String loginUrl) {
        this.api = api;
        var request = VaadinRequest.getCurrent();
        if (request != null && request.getCookies() != null) {
            var cookies = request.getCookies();
            for (var cookie : cookies) {
                if (!cookieHeader.isEmpty()) cookieHeader += "; ";
                cookieHeader += cookie.getName() + "=" + cookie.getValue();
            }
        }
        addClassName("app-shell");
        setSizeFull();
        setPadding(false);
        setSpacing(false);

        Anchor brand = new Anchor("/", "🌱 Ecometrics");
        brand.addClassName("brand");
        Anchor login = new Anchor(loginUrl, "Log in / sign up");
        login.setTarget("_blank");
        HorizontalLayout nav = new HorizontalLayout(brand, login);
        nav.setWidthFull();
        nav.setJustifyContentMode(JustifyContentMode.BETWEEN);
        nav.addClassName("top-nav");

        Div hero = new Div();
        hero.addClassName("hero");
        hero.add(new Span("A clearer picture of your carbon footprint"),
                new H1("Know your impact. Change what comes next."),
                new Paragraph("Estimate monthly emissions from electricity, travel, food and household activities. See where your footprint comes from and explore practical ways to reduce it."));

        VerticalLayout calculator = section("Monthly footprint calculator");
        calculator.add(new Paragraph("Enter your monthly activity. The existing Ecometrics API performs the calculation."));
        diet.setItems("vegan", "vegetarian", "pescatarian", "mixed", "meat_heavy");
        diet.setValue("mixed");
        diet.setHelperText("Choose the closest match");
        HorizontalLayout fields1 = row(kwh, diet, lpg, waste);
        HorizontalLayout fields2 = row(car, bike, bus, rail, flight);
        month.setValue(java.time.LocalDate.now().withDayOfMonth(1));
        Button calculate = new Button("Calculate my footprint", e -> calculate());
        calculate.addClassName("primary-button");
        Button save = new Button("Save this month", e -> saveAssessment());
        calculator.add(fields1, fields2, month, new HorizontalLayout(calculate, save), result);

        VerticalLayout context = section("Compare with documented benchmarks");
        context.add(new Paragraph("Benchmarks are fossil CO₂ per-capita values, so they are indicative context rather than directly equivalent to this lifestyle CO₂e estimate."));
        context.add(new Button("Load benchmarks", e -> loadBenchmarks()));
        context.add(benchmarks);

        VerticalLayout account = section("Accounts and saved history");
        account.add(new Paragraph("Login and saved-month history still use the original Next.js Better Auth service. This Java interface links to that login page; its session is not shared automatically with this separate app."));
        Anchor goLogin = new Anchor(loginUrl, "Open existing login page");
        goLogin.setTarget("_blank");
        account.add(goLogin);
        Button loadHistory = new Button("Load my saved history", e -> loadHistory());
        Button export = new Button("Download history as CSV", e -> exportHistory());
        VerticalLayout dashboard = section("Your saved assessments");
        dashboard.add(new Paragraph("Saved months are private to the signed-in account. Log in using the existing account service, then reload this Java app before loading history."),
                new HorizontalLayout(loadHistory, export), history);

        add(nav, hero, calculator, context, account, dashboard,
                new Paragraph("Estimates are for awareness and personal decision-making, not formal carbon accounting."));
        getElement().getThemeList().add("dark");
    }

    private void calculate() {
        try {
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("car", value(car)); km.put("bike", value(bike)); km.put("bus", value(bus));
            km.put("rail", value(rail)); km.put("flight", value(flight));
            Map<String, Object> input = new LinkedHashMap<>();
            input.put("kwh", value(kwh)); input.put("diet", diet.getValue()); input.put("km", km);
            input.put("lpgKg", value(lpg)); input.put("wasteKg", value(waste));
            JsonNode data = api.calculate(input);
            lastInput = input;
            result.removeAll();
            result.addClassName("result-card");
            result.add(new H2(String.format("%.1f kg CO₂e / month", data.path("totalKgCO2e").asDouble())));
            result.add(new H3("Category breakdown"));
            JsonNode breakdown = data.path("breakdown");
            breakdown.fields().forEachRemaining(item -> result.add(new Paragraph(
                    title(item.getKey()) + ": " + item.getValue().asDouble() + " kg CO₂e")));
            result.add(new H3("Suggested actions"));
            data.path("recommendations").forEach(rec -> result.add(new Paragraph(
                    "• " + rec.path("action").asText() + " — up to " +
                            rec.path("savingKgPerMonth").asDouble() + " kg CO₂e/month")));
        } catch (Exception ex) {
            Notification.show("Could not reach the API. Start the existing backend at http://localhost:4000.", 5000, Notification.Position.MIDDLE);
        }
    }

    private void saveAssessment() {
        if (lastInput == null) {
            Notification.show("Calculate your footprint first.");
            return;
        }
        try {
            if (cookieHeader.isBlank()) {
                Notification.show("Log in through the existing account page, then reload this app.", 5000, Notification.Position.MIDDLE);
                return;
            }
            Map<String, Object> body = new LinkedHashMap<>(lastInput);
            body.put("month", month.getValue() == null ? YearMonth.now().toString() : month.getValue().format(DateTimeFormatter.ofPattern("yyyy-MM")));
            api.save(body, cookieHeader);
            Notification.show("Assessment saved.");
            loadHistory();
        } catch (Exception ex) {
            Notification.show("Could not save. Please log in through the existing account page and reload.", 5000, Notification.Position.MIDDLE);
        }
    }

    private void loadHistory() {
        try {
            if (cookieHeader.isBlank()) throw new IllegalStateException("No account cookie");
            JsonNode rows = api.history(cookieHeader);
            history.removeAll();
            if (!rows.isArray() || rows.isEmpty()) {
                history.add(new Paragraph("No saved assessments yet."));
                return;
            }
            rows.forEach(row -> {
                String id = row.path("_id").asText();
                HorizontalLayout record = new HorizontalLayout();
                record.setWidthFull();
                record.setJustifyContentMode(JustifyContentMode.BETWEEN);
                record.add(new Span(row.path("month").asText()), new Span(
                        String.format("%.1f kg CO₂e", row.path("result").path("totalKgCO2e").asDouble())));
                record.add(new Button("Delete", event -> {
                    try { api.delete(id, cookieHeader); loadHistory(); }
                    catch (Exception ex) { Notification.show("Could not delete this assessment."); }
                }));
                history.add(record);
            });
        } catch (Exception ex) {
            history.removeAll();
            history.add(new Paragraph("History needs a valid login session. Open the existing login page, then reload this Java app."));
        }
    }

    private void exportHistory() {
        try {
            JsonNode rows = api.history(cookieHeader);
            StringBuilder csv = new StringBuilder("month,totalKgCO2e\n");
            rows.forEach(row -> csv.append(row.path("month").asText()).append(',')
                    .append(row.path("result").path("totalKgCO2e").asDouble()).append('\n'));
            String data = java.util.Base64.getEncoder().encodeToString(csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            UI.getCurrent().getPage().executeJs("const a=document.createElement('a');a.href='data:text/csv;base64,'+$0;a.download='ecometrics-history.csv';a.click()", data);
        } catch (Exception ex) {
            Notification.show("Log in first to export your saved history.");
        }
    }

    private void loadBenchmarks() {
        try {
            JsonNode data = api.benchmarks();
            benchmarks.removeAll();
            benchmarks.addClassName("result-card");
            benchmarks.add(new H3("Per-capita benchmarks"));
            data.path("perCapita").forEach(item -> benchmarks.add(new Paragraph(
                    item.path("region").asText() + ": " + item.path("monthlyKgCO2").asText() +
                            " kg CO₂/month · " + item.path("year").asText() + " · " + item.path("source").asText())));
            benchmarks.add(new Paragraph(data.path("note").asText()));
        } catch (Exception ex) {
            Notification.show("Could not load benchmarks. Check that the existing backend is running.", 5000, Notification.Position.MIDDLE);
        }
    }

    private static NumberField number(String label, String unit) {
        NumberField field = new NumberField(label);
        field.setSuffixComponent(new Span(unit));
        field.setMin(0);
        field.setStep(1);
        field.setValue(0d);
        return field;
    }

    private static double value(NumberField field) { return field.getValue() == null ? 0 : field.getValue(); }
    private static HorizontalLayout row(Component... items) {
        HorizontalLayout row = new HorizontalLayout(items);
        row.setWidthFull(); row.setFlexGrow(1, items);
        row.addClassName("input-row");
        return row;
    }
    private static VerticalLayout section(String title) {
        VerticalLayout layout = new VerticalLayout(new H2(title));
        layout.addClassName("content-card");
        layout.setWidthFull();
        return layout;
    }
    private static String title(String key) {
        return key.substring(0, 1).toUpperCase() + key.substring(1);
    }
}
