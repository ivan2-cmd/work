package edu.car;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TelemetryDashboard extends Application {

    private final TelemetryClient client = new TelemetryClient();
    private Timeline staleTimeline;
    private volatile long lastMessageAt = 0;

    private Gauge speedGauge, rpmGauge;
    private ProgressBar fuelBar;
    private Label fuelText, connectionLabel, gearLabel, engineLabel, coolantLabel,
            oilLabel, voltageLabel, outsideLabel, fuelRateLabel, tripLabel;
    private VBox warningsBox;
    private XYChart.Series<Number, Number> speedSeries;
    private int lastTripSeconds = -1;
    private final Map<String, Label> tireLabels = new HashMap<>();

    @Override
    public void start(Stage stage) {
        speedGauge = new Gauge("Скорость", "км/ч", 0, 220);
        rpmGauge = new Gauge("Обороты", "об/мин", 0, 7000);

        fuelBar = new ProgressBar(0);
        fuelBar.setPrefWidth(300);
        fuelText = new Label("—");
        connectionLabel = new Label("Нет связи с автомобилем");
        connectionLabel.setStyle("-fx-text-fill: #b00020; -fx-font-weight: bold;");
        gearLabel = new Label("Передача: —");
        engineLabel = new Label("Двигатель: —");
        coolantLabel = new Label("Охлаждающая жидкость: —");
        oilLabel = new Label("Масло: —");
        voltageLabel = new Label("Напряжение: —");
        outsideLabel = new Label("Снаружи: —");
        fuelRateLabel = new Label("Расход: —");
        tripLabel = new Label("Поездка: —");
        warningsBox = new VBox(4);
        warningsBox.setPadding(new Insets(8));
        warningsBox.setStyle("-fx-border-color: #cfd8dc; -fx-border-radius: 6; -fx-background-radius: 6;");

        speedSeries = new XYChart.Series<>();
        speedSeries.setName("Скорость, км/ч");

        Parent root = buildUi();
        ScrollPane scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);

        stage.setTitle("Бортовой компьютер — виртуальный автомобиль");
        stage.setScene(new Scene(scrollPane, 1180, 860));
        stage.show();

        // Запускаем сетевой клиент
        client.start(
                data -> Platform.runLater(() -> updateUi(data)),
                () -> Platform.runLater(() -> setConnection(false))
        );

        // Таймер для проверки потери связи
        staleTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (lastMessageAt == 0 || System.currentTimeMillis() - lastMessageAt > 3000) {
                setConnection(false);
            }
        }));
        staleTimeline.setCycleCount(Animation.INDEFINITE);
        staleTimeline.play();
    }

    private Parent buildUi() {
        Label title = new Label("Бортовой компьютер");
        title.setFont(Font.font("System", FontWeight.BOLD, 22));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(12, title, spacer, connectionLabel);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(10));

        HBox gauges = new HBox(10, speedGauge, rpmGauge);
        VBox fuelBox = new VBox(6, new Label("Топливо"), fuelBar, fuelText);
        fuelBox.setPadding(new Insets(6));

        VBox left = new VBox(14, gauges, fuelBox, buildTirePanel());
        left.setPadding(new Insets(10));
        left.setPrefWidth(560);

        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Секунды поездки");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("км/ч");
        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setCreateSymbols(false);
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setPrefHeight(260);
        chart.getData().add(speedSeries);

        VBox right = new VBox(10, new Label("Предупреждения"), warningsBox, chart,
                new Label("Прочие параметры"), gearLabel, engineLabel, coolantLabel,
                oilLabel, voltageLabel, outsideLabel, fuelRateLabel, tripLabel);
        right.setPadding(new Insets(10));
        HBox.setHgrow(right, Priority.ALWAYS);

        BorderPane root = new BorderPane(new HBox(10, left, right));
        root.setTop(top);
        return root;
    }

    private GridPane buildTirePanel() {
        Label fl = new Label("Переднее левое: —"); Label fr = new Label("Переднее правое: —");
        Label rl = new Label("Заднее левое: —"); Label rr = new Label("Заднее правое: —");
        tireLabels.put("FL", fl); tireLabels.put("FR", fr); tireLabels.put("RL", rl); tireLabels.put("RR", rr);

        GridPane gp = new GridPane();
        gp.setHgap(10); gp.setVgap(8); gp.setPadding(new Insets(6));
        gp.add(fl, 0, 0); gp.add(new Label("ПЕРЕД"), 1, 0); gp.add(fr, 2, 0);
        gp.add(rl, 0, 2); gp.add(new Label("ЗАД"), 1, 2); gp.add(rr, 2, 2);
        return gp;
    }

    private void updateUi(TelemetryData t) {
        lastMessageAt = System.currentTimeMillis();
        setConnection(true);

        speedGauge.setValue(t.speedKmh);
        rpmGauge.setValue(t.rpm);
        fuelBar.setProgress(Math.max(0, Math.min(1, t.fuelLiters / 50.0)));
        fuelText.setText(String.format(Locale.ROOT, "%.1f л из 50 л", t.fuelLiters));

        gearLabel.setText("Передача: " + t.gear);
        engineLabel.setText(t.engineRunning ? "Двигатель: работает" : "Двигатель: заглушён");
        coolantLabel.setText(String.format(Locale.ROOT, "Охлаждающая жидкость: %.1f °C", t.coolantC));
        oilLabel.setText(String.format(Locale.ROOT, "Масло: %.1f %%", t.oilPercent));
        voltageLabel.setText(String.format(Locale.ROOT, "Напряжение: %.2f В", t.voltageV));
        outsideLabel.setText(String.format(Locale.ROOT, "Снаружи: %.1f °C", t.outsideC));

        if (t.speedKmh > 0) {
            fuelRateLabel.setText(String.format(Locale.ROOT, "Расход: %.1f л/100 км", 100.0 * t.fuelRateLph / t.speedKmh));
        } else {
            fuelRateLabel.setText(String.format(Locale.ROOT, "Расход: %.2f л/ч", t.fuelRateLph));
        }
        tripLabel.setText(String.format(Locale.ROOT, "Поездка: %d с, сообщение #%d", t.tripSeconds, t.sequence));

        updateTire("FL", "Переднее левое", t.tireFrontLeftBar);
        updateTire("FR", "Переднее правое", t.tireFrontRightBar);
        updateTire("RL", "Заднее левое", t.tireRearLeftBar);
        updateTire("RR", "Заднее правое", t.tireRearRightBar);

        updateWarnings(t);
        updateChart(t);
    }

    private void updateTire(String key, String title, double pressure) {
        Label label = tireLabels.get(key);
        if (label != null) {
            label.setText(String.format(Locale.ROOT, "%s: %.2f бар", title, pressure));
            label.setTextFill(pressure < 2.0 ? Color.web("#b00020") : Color.web("#263238"));
        }
    }

    private void updateWarnings(TelemetryData t) {
        List<String> warnings = new ArrayList<>();
        if (t.engineError) warnings.add("Проверьте двигатель");
        if (t.tireFrontLeftBar < 2.0) warnings.add(String.format(Locale.ROOT, "Переднее левое колесо: %.2f бар", t.tireFrontLeftBar));
        if (t.tireFrontRightBar < 2.0) warnings.add(String.format(Locale.ROOT, "Переднее правое колесо: %.2f бар", t.tireFrontRightBar));
        if (t.tireRearLeftBar < 2.0) warnings.add(String.format(Locale.ROOT, "Заднее левое колесо: %.2f бар", t.tireRearLeftBar));
        if (t.tireRearRightBar < 2.0) warnings.add(String.format(Locale.ROOT, "Заднее правое колесо: %.2f бар", t.tireRearRightBar));
        if (t.oilPercent < 25.0) warnings.add("Низкий уровень масла");
        if (t.coolantC >= 105.0) warnings.add("Высокая температура охлаждающей жидкости");

        warningsBox.getChildren().clear();
        if (warnings.isEmpty()) {
            Label ok = new Label("Нет предупреждений");
            ok.setTextFill(Color.web("#607d8b"));
            warningsBox.getChildren().add(ok);
            return;
        }
        for (String warning : warnings) {
            Label label = new Label("⚠ " + warning);
            label.setTextFill(Color.web("#b00020"));
            label.setWrapText(true);
            warningsBox.getChildren().add(label);
        }
    }

    private void updateChart(TelemetryData t) {
        if (lastTripSeconds >= 0 && t.tripSeconds < lastTripSeconds) speedSeries.getData().clear();
        lastTripSeconds = t.tripSeconds;
        speedSeries.getData().add(new XYChart.Data<>(t.tripSeconds, t.speedKmh));
        while (speedSeries.getData().size() > 180) speedSeries.getData().remove(0);
    }

    private void setConnection(boolean connected) {
        if (connectionLabel == null) return;
        connectionLabel.setText(connected ? "Связь с автомобилем установлена" : "Нет связи с автомобилем");
        connectionLabel.setStyle(connected ? "-fx-text-fill: #1b5e20; -fx-font-weight: bold;" : "-fx-text-fill: #b00020; -fx-font-weight: bold;");
    }

    @Override
    public void stop() {
        if (staleTimeline != null) staleTimeline.stop();
        client.stop();
    }

    public static void main(String[] args) { launch(args); }
}