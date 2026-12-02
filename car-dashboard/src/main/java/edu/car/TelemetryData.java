package edu.car;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TelemetryData {
    public final int sequence;
    public final int tripSeconds;
    public final boolean engineRunning;
    public final int speedKmh;
    public final int rpm;
    public final double coolantC;
    public final double fuelLiters;
    public final double fuelRateLph;
    public final double oilPercent;
    public final double voltageV;
    public final double tireFrontLeftBar;
    public final double tireFrontRightBar;
    public final double tireRearLeftBar;
    public final double tireRearRightBar;
    public final boolean engineError;
    public final String gear;
    public final double outsideC;

    public TelemetryData(int sequence, int tripSeconds, boolean engineRunning, int speedKmh, int rpm,
                         double coolantC, double fuelLiters, double fuelRateLph, double oilPercent,
                         double voltageV, double tireFrontLeftBar, double tireFrontRightBar,
                         double tireRearLeftBar, double tireRearRightBar, boolean engineError,
                         String gear, double outsideC) {
        this.sequence = sequence;
        this.tripSeconds = tripSeconds;
        this.engineRunning = engineRunning;
        this.speedKmh = speedKmh;
        this.rpm = rpm;
        this.coolantC = coolantC;
        this.fuelLiters = fuelLiters;
        this.fuelRateLph = fuelRateLph;
        this.oilPercent = oilPercent;
        this.voltageV = voltageV;
        this.tireFrontLeftBar = tireFrontLeftBar;
        this.tireFrontRightBar = tireFrontRightBar;
        this.tireRearLeftBar = tireRearLeftBar;
        this.tireRearRightBar = tireRearRightBar;
        this.engineError = engineError;
        this.gear = gear;
        this.outsideC = outsideC;
    }

    public static TelemetryData parse(String json) {
        return new TelemetryData(
                integer(json, "sequence"), integer(json, "tripSeconds"),
                bool(json, "engineRunning"), integer(json, "speedKmh"),
                integer(json, "rpm"), decimal(json, "coolantC"),
                decimal(json, "fuelLiters"), decimal(json, "fuelRateLph"),
                decimal(json, "oilPercent"), decimal(json, "voltageV"),
                decimal(json, "tireFrontLeftBar"), decimal(json, "tireFrontRightBar"),
                decimal(json, "tireRearLeftBar"), decimal(json, "tireRearRightBar"),
                bool(json, "engineError"), string(json, "gear"),
                decimal(json, "outsideC")
        );
    }

    private static String raw(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\"([^\"]*)\"|true|false|-?\\d+(?:\\.\\d+)?)");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) throw new IllegalArgumentException("Нет поля: " + key);
        return matcher.group(2) != null ? matcher.group(2) : matcher.group(1);
    }

    private static int integer(String json, String key) { return Integer.parseInt(raw(json, key)); }
    private static double decimal(String json, String key) { return Double.parseDouble(raw(json, key)); }
    private static boolean bool(String json, String key) { return Boolean.parseBoolean(raw(json, key)); }
    private static String string(String json, String key) { return raw(json, key); }
}