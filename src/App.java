package com.denysov.clock;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.time.ZoneId;
import java.time.ZonedDateTime;

public class App extends Application {

    private static final Color FIRST_COLOR  = Color.web("#54d619");
    private static final Color SECOND_COLOR = Color.web("#223235");
    private static final Color BACKGROUND   = Color.web("#0f0f0f");
    private static final Color HANDS_COLOR  = Color.web("#ffffff");

    private static final double SIXTIETH = 2 * Math.PI / 60.0;
    private static final double TWELFTH  = SIXTIETH * 5.0;

    // Match your browser’s local time; change to systemDefault() if you prefer
    private static final ZoneId ZONE = ZoneId.of("Europe/Kyiv");

    private double clockRadius;
    private double secondsAngle, minutesAngle, hoursAngle;

    @Override
    public void start(Stage stage) {
        Canvas face  = new Canvas(800, 800);
        Canvas hands = new Canvas(800, 800);

        Pane root = new Pane(face, hands);
        Scene scene = new Scene(root, 800, 800, BACKGROUND);

        face.widthProperty().bind(scene.widthProperty());
        face.heightProperty().bind(scene.heightProperty());
        hands.widthProperty().bind(scene.widthProperty());
        hands.heightProperty().bind(scene.heightProperty());

        GraphicsContext faceGC  = face.getGraphicsContext2D();
        GraphicsContext handsGC = hands.getGraphicsContext2D();

        scene.widthProperty().addListener((o, a, b) -> drawFace(faceGC));
        scene.heightProperty().addListener((o, a, b) -> drawFace(faceGC));
        drawFace(faceGC);

        new AnimationTimer() {
            @Override public void handle(long now) {
                computeAnglesFromNow();
                drawHands(handsGC);
            }
        }.start();

        stage.setScene(scene);
        stage.setTitle("JavaFX Binary Analog Clock");
        stage.show();
    }

    private void drawFace(GraphicsContext gc) {
        double w = gc.getCanvas().getWidth();
        double h = gc.getCanvas().getHeight();

        double shortestSide = Math.min(w, h);
        clockRadius = shortestSide / 2.0 - shortestSide / 20.0;

        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, w, h);

        // 60-second ring cluster (6 rows) — matches script.js
        for (int r = 1; r <= 6; r++) {
            int v = 1 << (r - 1);
            Color current = FIRST_COLOR;

            for (int i = 0; i < 60; i++) {
                double angle = i * SIXTIETH - Math.PI / 2.0;  // same -π/2 offset as JS for markers
                if (i % v == 0) current = (current == FIRST_COLOR) ? SECOND_COLOR : FIRST_COLOR;

                double ringR = clockRadius - r * clockRadius / 15.0;
                double x = w / 2.0 + Math.cos(angle) * ringR;
                double y = h / 2.0 + Math.sin(angle) * ringR;

                double dotR = clockRadius / 40.0;
                gc.setFill(current);
                gc.fillOval(x - dotR, y - dotR, dotR * 2, dotR * 2);
            }
        }

        // 12-hour ring cluster (4 rows) — matches script.js
        for (int r = 1; r <= 4; r++) {
            int v = 1 << (r - 1);
            Color current = FIRST_COLOR;

            for (int i = 0; i < 12; i++) {
                double angle = i * TWELFTH - Math.PI / 2.0;  // same offset as JS
                if (i % v == 0) current = (current == FIRST_COLOR) ? SECOND_COLOR : FIRST_COLOR;

                double ringR = (clockRadius / 1.8) - r * clockRadius / 11.0;
                double x = w / 2.0 + Math.cos(angle) * ringR;
                double y = h / 2.0 + Math.sin(angle) * ringR;

                double dotR = clockRadius / 27.0;
                gc.setFill(current);
                gc.fillOval(x - dotR, y - dotR, dotR * 2, dotR * 2);
            }
        }
    }

    private void computeAnglesFromNow() {
        ZonedDateTime t = ZonedDateTime.now(ZONE);

        double sec = t.getSecond() + t.getNano() / 1e9;
        double min = t.getMinute() + sec / 60.0;
        double hr  = (t.getHour() % 12) + min / 60.0; // 12 → 0 on a 12h dial

        secondsAngle = SIXTIETH * sec;               // no -π/2 here (JS doesn’t)
        minutesAngle = SIXTIETH * min;
        hoursAngle   = (2 * Math.PI / 12.0) * hr;
    }

    private void drawHands(GraphicsContext gc) {
        double w = gc.getCanvas().getWidth();
        double h = gc.getCanvas().getHeight();
        double cx = w / 2.0, cy = h / 2.0;

        gc.clearRect(0, 0, w, h);

        double handWidth = clockRadius / 130.0;
        gc.setFill(HANDS_COLOR);
        gc.setStroke(HANDS_COLOR);
        gc.setLineWidth(handWidth);

        // Rotated rectangles (same visual as JS: rotate by raw angle; draw upward with positive height)
        drawRotatedRect(gc, cx, cy, secondsAngle, handWidth,  clockRadius - clockRadius / 15.0);
        drawRotatedRect(gc, cx, cy, minutesAngle, handWidth,  clockRadius - clockRadius / 5.0);
        drawRotatedRect(gc, cx, cy, hoursAngle,   handWidth,  clockRadius - clockRadius / 1.5);

        // Two outlines + center dot (same sizes as JS)
        double r1 = clockRadius / 1.87;
        gc.strokeOval(cx - r1, cy - r1, 2 * r1, 2 * r1);
        gc.strokeOval(cx - clockRadius, cy - clockRadius, 2 * clockRadius, 2 * clockRadius);

        double rCenter1 = clockRadius / 30.0;
        gc.fillOval(cx - rCenter1, cy - rCenter1, 2 * rCenter1, 2 * rCenter1);

        gc.setFill(BACKGROUND);
        double rCenter2 = clockRadius / 33.0;
        gc.fillOval(cx - rCenter2, cy - rCenter2, 2 * rCenter2, 2 * rCenter2);

        gc.setFill(HANDS_COLOR);
    }

    // IMPORTANT FIX: rotate by the raw angle (no -90°). The rect is already "up" by default, matching the JS approach:contentReference[oaicite:1]{index=1}.
    private void drawRotatedRect(GraphicsContext gc, double cx, double cy, double angleRad,
                                 double rectWidth, double rectLength /* positive */) {
        gc.save();
        gc.translate(cx, cy);
        gc.rotate(Math.toDegrees(angleRad));  // ← no -90°
        gc.fillRect(-rectWidth / 2.0, -rectLength, rectWidth, rectLength);
        gc.restore();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
