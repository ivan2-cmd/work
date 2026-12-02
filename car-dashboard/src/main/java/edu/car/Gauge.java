package edu.car;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.Locale;

public class Gauge extends Canvas {
    private final String title;
    private final String unit;
    private final double min;
    private final double max;
    private double value;

    public Gauge(String title, String unit, double min, double max) {
        super(260, 180);
        this.title = title;
        this.unit = unit;
        this.min = min;
        this.max = max;
        setValue(min);
    }

    public void setValue(double newValue) {
        value = Math.max(min, Math.min(max, newValue));
        draw();
    }

    private void draw() {
        GraphicsContext g = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();
        g.clearRect(0, 0, w, h);

        double cx = w / 2.0;
        double cy = h * 0.58;
        double r = Math.min(w, h) * 0.42;

        g.setLineWidth(14);
        g.setStroke(Color.web("#dddddd"));
        g.strokeArc(cx - r, cy - r, 2 * r, 2 * r, 225, -270, ArcType.OPEN);

        double fraction = (value - min) / (max - min);
        g.setStroke(fraction > 0.8 ? Color.web("#c62828") : Color.web("#2e7d32"));
        g.strokeArc(cx - r, cy - r, 2 * r, 2 * r, 225, -270 * fraction, ArcType.OPEN);

        g.setStroke(Color.GRAY);
        g.setLineWidth(2);
        for (int i = 0; i <= 10; i++) {
            double angle = Math.toRadians(225 - 270.0 * i / 10.0);
            double x1 = cx + (r - 18) * Math.cos(angle);
            double y1 = cy - (r - 18) * Math.sin(angle);
            double x2 = cx + (r - 4) * Math.cos(angle);
            double y2 = cy - (r - 4) * Math.sin(angle);
            g.strokeLine(x1, y1, x2, y2);
        }

        double needleAngle = Math.toRadians(225 - 270.0 * fraction);
        double nx = cx + (r - 22) * Math.cos(needleAngle);
        double ny = cy - (r - 22) * Math.sin(needleAngle);
        g.setStroke(Color.web("#263238"));
        g.setLineWidth(4);
        g.strokeLine(cx, cy, nx, ny);
        g.setFill(Color.web("#263238"));
        g.fillOval(cx - 6, cy - 6, 12, 12);

        g.setFill(Color.web("#263238"));
        g.setFont(Font.font("System", FontWeight.BOLD, 22));
        String valueText = String.format(Locale.ROOT, "%.0f", value);
        g.fillText(valueText, cx - valueText.length() * 6, cy + 42);

        g.setFont(Font.font("System", 12));
        g.setFill(Color.GRAY);
        g.fillText(unit, cx - 12, cy + 60);

        g.setFill(Color.web("#37474f"));
        g.setFont(Font.font("System", FontWeight.BOLD, 13));
        g.fillText(title, cx - title.length() * 3.5, 18);
    }
}