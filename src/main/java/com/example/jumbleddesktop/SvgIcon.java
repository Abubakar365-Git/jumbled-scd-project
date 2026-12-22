package com.example.jumbleddesktop;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small JavaFX vector icon loaded from the application's bundled SVG assets. */
public final class SvgIcon extends Group {
    private static final Pattern PATH = Pattern.compile("<path\\b([^>]*)/?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern ATTRIBUTE = Pattern.compile("([\\w-]+)=\"([^\"]*)\"");
    private String iconName;
    private double iconSize = 20;
    private String iconColor = "#4058e8";

    public SvgIcon() { }
    public SvgIcon(String iconName, double iconSize, String iconColor) {
        this.iconName = iconName;
        this.iconSize = iconSize;
        this.iconColor = iconColor;
        refresh();
    }

    public void setIconName(String iconName) { this.iconName = iconName; refresh(); }
    public void setIconSize(double iconSize) { this.iconSize = iconSize; refresh(); }
    public void setIconColor(String iconColor) { this.iconColor = iconColor; refresh(); }
    public String getIconName() { return iconName; }
    public double getIconSize() { return iconSize; }
    public String getIconColor() { return iconColor; }

    private void refresh() {
        getChildren().clear();
        if (iconName == null || iconName.isBlank()) return;
        String resource = "/com/example/jumbleddesktop/icons/" + iconName + ".svg";
        try (var stream = SvgIcon.class.getResourceAsStream(resource)) {
            if (stream == null) throw new IllegalArgumentException("Missing icon asset: " + resource);
            String svg = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            Matcher paths = PATH.matcher(svg);
            while (paths.find()) {
                Matcher attributes = ATTRIBUTE.matcher(paths.group(1));
                String data = null, fill = "currentColor", stroke = "none", strokeWidth = "1.8";
                while (attributes.find()) {
                    switch (attributes.group(1)) {
                        case "d" -> data = attributes.group(2);
                        case "fill" -> fill = attributes.group(2);
                        case "stroke" -> stroke = attributes.group(2);
                        case "stroke-width" -> strokeWidth = attributes.group(2);
                    }
                }
                if (data == null) continue;
                SVGPath path = new SVGPath();
                path.setContent(data);
                path.setFill(fill.equalsIgnoreCase("none") ? Color.TRANSPARENT : color(fill));
                if (!stroke.equalsIgnoreCase("none")) {
                    path.setStroke(color(stroke));
                    path.setStrokeWidth(Double.parseDouble(strokeWidth));
                }
                getChildren().add(path);
            }
            if (getChildren().isEmpty()) throw new IllegalArgumentException("SVG has no path data: " + resource);
            double scale = iconSize / 24.0;
            setScaleX(scale);
            setScaleY(scale);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load icon " + iconName, e);
        }
    }

    private Color color(String value) {
        return value.equalsIgnoreCase("currentColor") ? Color.web(iconColor) : Color.web(value);
    }
}
