package com.sync30.extracteurmail;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/**
 * Scalable native paths. The original 24-unit coordinates are transformed only
 * at draw time; the same shapes work at any display density and font scale.
 * Lucide 0.456.0 (ISC), Simple Icons 13.21.0 (CC0), see ICON-LICENSE.txt.
 */
final class Icons extends Drawable {
    private final String name;
    private final int ink;
    private final Path outline;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader gradient;
    private int opacity = 255;

    static Drawable get(String name, int color) {
        return new Icons(name == null ? "info" : name, color);
    }

    private Icons(String name, int color) {
        this.name = name;
        ink = color;
        outline = pathFor(name);
        brush.setStrokeJoin(Paint.Join.ROUND);
        brush.setStrokeCap(Paint.Cap.ROUND);
        brush.setStrokeWidth(1.9f);
        boolean solid = name.startsWith("site-") || name.equals("star-filled")
                || name.equals("pause") || name.equals("stop") || name.equals("play");
        brush.setStyle(solid ? Paint.Style.FILL : Paint.Style.STROKE);
        if (name.equals("site-google")) {
            int blue=0xff4285f4, green=0xff34a853, yellow=0xfffbbc05, red=0xffea4335;
            gradient = new SweepGradient(12, 12,
                new int[]{blue, blue, green, green, yellow, yellow, red, red, blue, blue},
                new float[]{0f, .11f, .111f, .428f, .429f, .571f, .572f, .887f, .888f, 1f});
        } else if (name.equals("site-instagram")) {
            gradient = new LinearGradient(2, 24, 21, 0,
                new int[]{0xffffc04a, 0xfffc5256, 0xffe63088, 0xff885afa},
                null, Shader.TileMode.CLAMP);
        } else gradient = null;
    }

    @Override public int getIntrinsicWidth() { return 24; }
    @Override public int getIntrinsicHeight() { return 24; }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public void setAlpha(int a) { opacity = Math.max(0, Math.min(255, a)); invalidateSelf(); }
    @Override public int getAlpha() { return opacity; }
    @Override public void setColorFilter(ColorFilter f) { brush.setColorFilter(f); invalidateSelf(); }

    private void color(int c) {
        brush.setColor(c);
        brush.setAlpha(Color.alpha(c) * opacity / 255);
    }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        int n = c.save();
        float s = Math.min(b.width(), b.height()) / 24f;
        c.translate(b.exactCenterX(), b.exactCenterY());
        c.scale(s, s);
        c.translate(-12, -12);
        color(ink);
        switch (name) {
            case "site-google":
            case "site-instagram":
                color(Color.WHITE);
                brush.setShader(gradient);
                break;
            case "site-youtube":
                color(Color.WHITE);
                c.drawRect(7, 7, 17, 17, brush);
                color(0xffff0033);
                break;
            case "site-linkedin":
                color(Color.WHITE);
                c.drawRect(2, 2, 22, 22, brush);
                color(0xff0a66c2);
                break;
            case "site-tiktok":
                c.scale(.92f, .92f, 12, 12);
                c.translate(-.9f, -.8f);
                color(0xff25f4ee); c.drawPath(outline, brush);
                c.translate(1.8f, 1.6f);
                color(0xffff2850); c.drawPath(outline, brush);
                c.translate(-.9f, -.8f);
                color(Color.green(ink)>128 ? Color.WHITE : 0xff101217);
                break;
            case "site-x":
            case "site-github":
                color(Color.green(ink)>128 ? Color.WHITE : 0xff101217);
                break;
            case "site-chatgpt":
                color(Color.green(ink)>128 ? 0xff61e4c2 : 0xff08785f);
                break;
        }
        c.drawPath(outline, brush);
        c.restoreToCount(n);
    }

    private static Path pathFor(String name) {
        Path p = new Path();
        switch (name) {
            case "search":
                p.addCircle(11, 11, 8, Path.Direction.CW);
                p.moveTo(21, 21);
                p.lineTo(16.7f, 16.7f);
                break;
            case "filter":
                p.moveTo(22, 3);
                p.lineTo(2, 3);
                p.lineTo(10, 12.46f);
                p.lineTo(10, 19);
                p.lineTo(14, 21);
                p.lineTo(14, 12.46f);
                p.lineTo(22, 3);
                p.close();
                break;
            case "download":
                p.moveTo(21, 15);
                p.lineTo(21, 19);
                p.cubicTo(21, 20.105f, 20.105f, 21, 19, 21);
                p.lineTo(5, 21);
                p.cubicTo(3.895f, 21, 3, 20.105f, 3, 19);
                p.lineTo(3, 15);
                p.moveTo(7, 10);
                p.lineTo(12, 15);
                p.lineTo(17, 10);
                p.moveTo(12, 15);
                p.lineTo(12, 3);
                break;
            case "more":
                p.addCircle(12, 12, 1, Path.Direction.CW);
                p.addCircle(12, 5, 1, Path.Direction.CW);
                p.addCircle(12, 19, 1, Path.Direction.CW);
                break;
            case "x":
                p.moveTo(18, 6);
                p.lineTo(6, 18);
                p.moveTo(6, 6);
                p.lineTo(18, 18);
                break;
            case "copy":
                p.addRoundRect(8, 8, 22, 22, 2, 2, Path.Direction.CW);
                p.moveTo(4, 16);
                p.cubicTo(2.9f, 16, 2, 15.1f, 2, 14);
                p.lineTo(2, 4);
                p.cubicTo(2, 2.9f, 2.9f, 2, 4, 2);
                p.lineTo(14, 2);
                p.cubicTo(15.1f, 2, 16, 2.9f, 16, 4);
                break;
            case "trash":
            case "trash-2":
                p.moveTo(3, 6);
                p.lineTo(21, 6);
                p.moveTo(19, 6);
                p.lineTo(19, 20);
                p.cubicTo(19, 21, 18, 22, 17, 22);
                p.lineTo(7, 22);
                p.cubicTo(6, 22, 5, 21, 5, 20);
                p.lineTo(5, 6);
                p.moveTo(8, 6);
                p.lineTo(8, 4);
                p.cubicTo(8, 3, 9, 2, 10, 2);
                p.lineTo(14, 2);
                p.cubicTo(15, 2, 16, 3, 16, 4);
                p.lineTo(16, 6);
                p.moveTo(10, 11);
                p.lineTo(10, 17);
                p.moveTo(14, 11);
                p.lineTo(14, 17);
                break;
            case "check":
                p.moveTo(20, 6);
                p.lineTo(9, 17);
                p.lineTo(4, 12);
                break;
            case "mail":
                p.addRoundRect(2, 4, 22, 20, 2, 2, Path.Direction.CW);
                p.moveTo(22, 7);
                p.lineTo(13.03f, 12.7f);
                p.cubicTo(12.4f, 13.095f, 11.6f, 13.095f, 10.97f, 12.7f);
                p.lineTo(2, 7);
                break;
            case "chevron-right":
                p.moveTo(9, 18);
                p.lineTo(15, 12);
                p.lineTo(9, 6);
                break;
            case "arrow-left":
                p.moveTo(12, 19);
                p.lineTo(5, 12);
                p.lineTo(12, 5);
                p.moveTo(19, 12);
                p.lineTo(5, 12);
                break;
            case "users":
                p.moveTo(16, 21);
                p.lineTo(16, 19);
                p.cubicTo(16, 16.791f, 14.209f, 15, 12, 15);
                p.lineTo(6, 15);
                p.cubicTo(3.791f, 15, 2, 16.791f, 2, 19);
                p.lineTo(2, 21);
                p.addCircle(9, 7, 4, Path.Direction.CW);
                p.moveTo(22, 21);
                p.lineTo(22, 19);
                p.cubicTo(21.999f, 17.177f, 20.765f, 15.586f, 19, 15.13f);
                p.moveTo(16, 3.13f);
                p.cubicTo(17.77f, 3.583f, 19.008f, 5.178f, 19.008f, 7.005f);
                p.cubicTo(19.008f, 8.832f, 17.77f, 10.427f, 16, 10.88f);
                break;
            case "check-square":
                p.addRoundRect(3, 3, 21, 21, 2, 2, Path.Direction.CW);
                p.moveTo(9, 12);
                p.lineTo(11, 14);
                p.lineTo(15, 10);
                break;
            case "globe":
                p.addCircle(12, 12, 10, Path.Direction.CW);
                p.moveTo(12, 2);
                p.cubicTo(6.667f, 7.6f, 6.667f, 16.4f, 12, 22);
                p.cubicTo(17.333f, 16.4f, 17.333f, 7.6f, 12, 2);
                p.moveTo(2, 12);
                p.lineTo(22, 12);
                break;
            case "home":
                p.moveTo(15, 21);
                p.lineTo(15, 13);
                p.cubicTo(15, 12.448f, 14.552f, 12, 14, 12);
                p.lineTo(10, 12);
                p.cubicTo(9.448f, 12, 9, 12.448f, 9, 13);
                p.lineTo(9, 21);
                p.moveTo(3, 10);
                p.cubicTo(3, 9.411f, 3.259f, 8.852f, 3.709f, 8.472f);
                p.lineTo(10.709f, 2.473f);
                p.cubicTo(11.454f, 1.843f, 12.546f, 1.843f, 13.291f, 2.473f);
                p.lineTo(20.291f, 8.472f);
                p.cubicTo(20.741f, 8.852f, 21, 9.411f, 21, 10);
                p.lineTo(21, 19);
                p.cubicTo(21, 20.105f, 20.105f, 21, 19, 21);
                p.lineTo(5, 21);
                p.cubicTo(3.895f, 21, 3, 20.105f, 3, 19);
                p.lineTo(3, 10);
                p.close();
                break;
            case "arrow-right":
                p.moveTo(5, 12);
                p.lineTo(19, 12);
                p.moveTo(12, 5);
                p.lineTo(19, 12);
                p.lineTo(12, 19);
                break;
            case "arrow-up-right":
                p.moveTo(7, 7);
                p.lineTo(17, 7);
                p.lineTo(17, 17);
                p.moveTo(7, 17);
                p.lineTo(17, 7);
                break;
            case "refresh-cw":
                p.moveTo(3, 12);
                p.cubicTo(3, 7.029f, 7.029f, 3, 12, 3);
                p.cubicTo(14.516f, 3.009f, 16.931f, 3.991f, 18.74f, 5.74f);
                p.lineTo(21, 8);
                p.moveTo(21, 3);
                p.lineTo(21, 8);
                p.lineTo(16, 8);
                p.moveTo(21, 12);
                p.cubicTo(21, 16.971f, 16.971f, 21, 12, 21);
                p.cubicTo(9.484f, 20.991f, 7.069f, 20.009f, 5.26f, 18.26f);
                p.lineTo(3, 16);
                p.moveTo(8, 16);
                p.lineTo(3, 16);
                p.lineTo(3, 21);
                break;
            case "mic":
                p.moveTo(12, 2);
                p.cubicTo(10.343f, 2, 9, 3.343f, 9, 5);
                p.lineTo(9, 12);
                p.cubicTo(9, 13.657f, 10.343f, 15, 12, 15);
                p.cubicTo(13.657f, 15, 15, 13.657f, 15, 12);
                p.lineTo(15, 5);
                p.cubicTo(15, 3.343f, 13.657f, 2, 12, 2);
                p.close();
                p.moveTo(19, 10);
                p.lineTo(19, 12);
                p.cubicTo(19, 15.866f, 15.866f, 19, 12, 19);
                p.cubicTo(8.134f, 19, 5, 15.866f, 5, 12);
                p.lineTo(5, 10);
                p.moveTo(12, 19);
                p.lineTo(12, 22);
                break;
            case "star":
            case "star-filled":
                p.moveTo(11.525f, 2.295f);
                p.cubicTo(11.614f, 2.114f, 11.798f, 2, 12, 2);
                p.cubicTo(12.202f, 2, 12.386f, 2.114f, 12.475f, 2.295f);
                p.lineTo(14.785f, 6.974f);
                p.cubicTo(15.094f, 7.599f, 15.69f, 8.033f, 16.38f, 8.134f);
                p.lineTo(21.546f, 8.89f);
                p.cubicTo(21.746f, 8.919f, 21.912f, 9.059f, 21.974f, 9.251f);
                p.cubicTo(22.036f, 9.442f, 21.984f, 9.653f, 21.84f, 9.794f);
                p.lineTo(18.104f, 13.432f);
                p.cubicTo(17.604f, 13.919f, 17.375f, 14.622f, 17.493f, 15.31f);
                p.lineTo(18.375f, 20.45f);
                p.cubicTo(18.41f, 20.65f, 18.329f, 20.852f, 18.165f, 20.971f);
                p.cubicTo(18.001f, 21.09f, 17.783f, 21.105f, 17.604f, 21.01f);
                p.lineTo(12.986f, 18.582f);
                p.cubicTo(12.368f, 18.258f, 11.631f, 18.258f, 11.013f, 18.582f);
                p.lineTo(6.396f, 21.01f);
                p.cubicTo(6.217f, 21.105f, 6, 21.089f, 5.836f, 20.97f);
                p.cubicTo(5.673f, 20.851f, 5.591f, 20.649f, 5.626f, 20.45f);
                p.lineTo(6.507f, 15.311f);
                p.cubicTo(6.625f, 14.622f, 6.397f, 13.92f, 5.896f, 13.432f);
                p.lineTo(2.16f, 9.795f);
                p.cubicTo(2.014f, 9.654f, 1.962f, 9.443f, 2.024f, 9.25f);
                p.cubicTo(2.087f, 9.058f, 2.253f, 8.917f, 2.454f, 8.889f);
                p.lineTo(7.619f, 8.134f);
                p.cubicTo(8.31f, 8.034f, 8.907f, 7.6f, 9.216f, 6.974f);
                p.lineTo(11.525f, 2.295f);
                p.close();
                break;
            case "history":
                p.moveTo(3, 12);
                p.cubicTo(3, 16.971f, 7.029f, 21, 12, 21);
                p.cubicTo(16.971f, 21, 21, 16.971f, 21, 12);
                p.cubicTo(21, 7.029f, 16.971f, 3, 12, 3);
                p.cubicTo(9.484f, 3.009f, 7.069f, 3.991f, 5.26f, 5.74f);
                p.lineTo(3, 8);
                p.moveTo(3, 3);
                p.lineTo(3, 8);
                p.lineTo(8, 8);
                p.moveTo(12, 7);
                p.lineTo(12, 12);
                p.lineTo(16, 14);
                break;
            case "settings":
                p.moveTo(12.22f, 2);
                p.lineTo(11.78f, 2);
                p.cubicTo(10.675f, 2, 9.78f, 2.895f, 9.78f, 4);
                p.lineTo(9.78f, 4.18f);
                p.cubicTo(9.779f, 4.894f, 9.398f, 5.553f, 8.78f, 5.91f);
                p.lineTo(8.35f, 6.16f);
                p.cubicTo(7.731f, 6.517f, 6.969f, 6.517f, 6.35f, 6.16f);
                p.lineTo(6.2f, 6.08f);
                p.cubicTo(5.244f, 5.529f, 4.023f, 5.855f, 3.47f, 6.81f);
                p.lineTo(3.25f, 7.19f);
                p.cubicTo(2.699f, 8.146f, 3.025f, 9.367f, 3.98f, 9.92f);
                p.lineTo(4.13f, 10.02f);
                p.cubicTo(4.745f, 10.375f, 5.126f, 11.03f, 5.13f, 11.74f);
                p.lineTo(5.13f, 12.25f);
                p.cubicTo(5.133f, 12.967f, 4.751f, 13.631f, 4.13f, 13.99f);
                p.lineTo(3.98f, 14.08f);
                p.cubicTo(3.025f, 14.633f, 2.699f, 15.854f, 3.25f, 16.81f);
                p.lineTo(3.47f, 17.19f);
                p.cubicTo(4.023f, 18.145f, 5.244f, 18.471f, 6.2f, 17.92f);
                p.lineTo(6.35f, 17.84f);
                p.cubicTo(6.969f, 17.483f, 7.731f, 17.483f, 8.35f, 17.84f);
                p.lineTo(8.78f, 18.09f);
                p.cubicTo(9.398f, 18.447f, 9.779f, 19.106f, 9.78f, 19.82f);
                p.lineTo(9.78f, 20);
                p.cubicTo(9.78f, 21.105f, 10.675f, 22, 11.78f, 22);
                p.lineTo(12.22f, 22);
                p.cubicTo(13.325f, 22, 14.22f, 21.105f, 14.22f, 20);
                p.lineTo(14.22f, 19.82f);
                p.cubicTo(14.221f, 19.106f, 14.602f, 18.447f, 15.22f, 18.09f);
                p.lineTo(15.65f, 17.84f);
                p.cubicTo(16.269f, 17.483f, 17.031f, 17.483f, 17.65f, 17.84f);
                p.lineTo(17.8f, 17.92f);
                p.cubicTo(18.756f, 18.471f, 19.977f, 18.145f, 20.53f, 17.19f);
                p.lineTo(20.75f, 16.8f);
                p.cubicTo(21.301f, 15.844f, 20.975f, 14.623f, 20.02f, 14.07f);
                p.lineTo(19.87f, 13.99f);
                p.cubicTo(19.249f, 13.631f, 18.867f, 12.967f, 18.87f, 12.25f);
                p.lineTo(18.87f, 11.75f);
                p.cubicTo(18.867f, 11.033f, 19.249f, 10.369f, 19.87f, 10.01f);
                p.lineTo(20.02f, 9.92f);
                p.cubicTo(20.975f, 9.367f, 21.301f, 8.146f, 20.75f, 7.19f);
                p.lineTo(20.53f, 6.81f);
                p.cubicTo(19.977f, 5.855f, 18.756f, 5.529f, 17.8f, 6.08f);
                p.lineTo(17.65f, 6.16f);
                p.cubicTo(17.031f, 6.517f, 16.269f, 6.517f, 15.65f, 6.16f);
                p.lineTo(15.22f, 5.91f);
                p.cubicTo(14.602f, 5.553f, 14.221f, 4.894f, 14.22f, 4.18f);
                p.lineTo(14.22f, 4);
                p.cubicTo(14.22f, 2.895f, 13.325f, 2, 12.22f, 2);
                p.lineTo(12.22f, 2);
                p.close();
                p.addCircle(12, 12, 3, Path.Direction.CW);
                break;
            case "scan":
                p.moveTo(3, 7);
                p.lineTo(3, 5);
                p.cubicTo(3, 3.895f, 3.895f, 3, 5, 3);
                p.lineTo(7, 3);
                p.moveTo(17, 3);
                p.lineTo(19, 3);
                p.cubicTo(20.105f, 3, 21, 3.895f, 21, 5);
                p.lineTo(21, 7);
                p.moveTo(21, 17);
                p.lineTo(21, 19);
                p.cubicTo(21, 20.105f, 20.105f, 21, 19, 21);
                p.lineTo(17, 21);
                p.moveTo(7, 21);
                p.lineTo(5, 21);
                p.cubicTo(3.895f, 21, 3, 20.105f, 3, 19);
                p.lineTo(3, 17);
                break;
            case "play":
                p.moveTo(6, 3);
                p.lineTo(20, 12);
                p.lineTo(6, 21);
                p.lineTo(6, 3);
                p.close();
                break;
            case "pause":
                p.addRoundRect(14, 4, 18, 20, 1, 1, Path.Direction.CW);
                p.addRoundRect(6, 4, 10, 20, 1, 1, Path.Direction.CW);
                break;
            case "stop":
            case "square":
                p.addRoundRect(3, 3, 21, 21, 2, 2, Path.Direction.CW);
                break;
            case "plus":
                p.moveTo(5, 12);
                p.lineTo(19, 12);
                p.moveTo(12, 5);
                p.lineTo(12, 19);
                break;
            case "monitor":
                p.addRoundRect(2, 3, 22, 17, 2, 2, Path.Direction.CW);
                p.moveTo(8, 21);
                p.lineTo(16, 21);
                p.moveTo(12, 17);
                p.lineTo(12, 21);
                break;
            case "smartphone":
                p.addRoundRect(5, 2, 19, 22, 2, 2, Path.Direction.CW);
                p.moveTo(12, 18);
                p.lineTo(12.01f, 18);
                break;
            case "translate":
            case "languages":
                p.moveTo(5, 8);
                p.lineTo(11, 14);
                p.moveTo(4, 14);
                p.lineTo(10, 8);
                p.lineTo(12, 5);
                p.moveTo(2, 5);
                p.lineTo(14, 5);
                p.moveTo(7, 2);
                p.lineTo(8, 2);
                p.moveTo(22, 22);
                p.lineTo(17, 12);
                p.lineTo(12, 22);
                p.moveTo(14, 18);
                p.lineTo(20, 18);
                break;
            case "external-link":
                p.moveTo(15, 3);
                p.lineTo(21, 3);
                p.lineTo(21, 9);
                p.moveTo(10, 14);
                p.lineTo(21, 3);
                p.moveTo(18, 13);
                p.lineTo(18, 19);
                p.cubicTo(18, 20.105f, 17.105f, 21, 16, 21);
                p.lineTo(5, 21);
                p.cubicTo(3.895f, 21, 3, 20.105f, 3, 19);
                p.lineTo(3, 8);
                p.cubicTo(3, 6.895f, 3.895f, 6, 5, 6);
                p.lineTo(11, 6);
                break;
            case "tabs":
            case "panels-top-left":
                p.addRoundRect(3, 3, 21, 21, 2, 2, Path.Direction.CW);
                p.moveTo(3, 9);
                p.lineTo(21, 9);
                p.moveTo(9, 21);
                p.lineTo(9, 9);
                break;
            case "shield":
                p.moveTo(20, 13);
                p.cubicTo(20, 18, 16.5f, 20.5f, 12.34f, 21.95f);
                p.cubicTo(12.122f, 22.024f, 11.886f, 22.02f, 11.67f, 21.94f);
                p.cubicTo(7.5f, 20.5f, 4, 18, 4, 13);
                p.lineTo(4, 6);
                p.cubicTo(4, 5.448f, 4.448f, 5, 5, 5);
                p.cubicTo(7, 5, 9.5f, 3.8f, 11.24f, 2.28f);
                p.cubicTo(11.678f, 1.906f, 12.322f, 1.906f, 12.76f, 2.28f);
                p.cubicTo(14.51f, 3.81f, 17, 5, 19, 5);
                p.cubicTo(19.552f, 5, 20, 5.448f, 20, 6);
                p.lineTo(20, 13);
                p.close();
                break;
            case "clock":
                p.addCircle(12, 12, 10, Path.Direction.CW);
                p.moveTo(12, 6);
                p.lineTo(12, 12);
                p.lineTo(16, 14);
                break;
            case "moon":
                p.moveTo(12, 3);
                p.cubicTo(9.515f, 5.485f, 9.515f, 9.515f, 12, 12);
                p.cubicTo(14.485f, 14.485f, 18.515f, 14.485f, 21, 12);
                p.cubicTo(21, 16.971f, 16.971f, 21, 12, 21);
                p.cubicTo(7.029f, 21, 3, 16.971f, 3, 12);
                p.cubicTo(3, 7.029f, 7.029f, 3, 12, 3);
                p.close();
                break;
            case "sun":
                p.addCircle(12, 12, 4, Path.Direction.CW);
                p.moveTo(12, 2);
                p.lineTo(12, 4);
                p.moveTo(12, 20);
                p.lineTo(12, 22);
                p.moveTo(4.93f, 4.93f);
                p.lineTo(6.34f, 6.34f);
                p.moveTo(17.66f, 17.66f);
                p.lineTo(19.07f, 19.07f);
                p.moveTo(2, 12);
                p.lineTo(4, 12);
                p.moveTo(20, 12);
                p.lineTo(22, 12);
                p.moveTo(6.34f, 17.66f);
                p.lineTo(4.93f, 19.07f);
                p.moveTo(19.07f, 4.93f);
                p.lineTo(17.66f, 6.34f);
                break;
            case "alert":
                p.moveTo(21.73f, 18);
                p.lineTo(13.73f, 4);
                p.cubicTo(13.375f, 3.373f, 12.71f, 2.986f, 11.99f, 2.986f);
                p.cubicTo(11.27f, 2.986f, 10.605f, 3.373f, 10.25f, 4);
                p.lineTo(2.25f, 18);
                p.cubicTo(1.891f, 18.622f, 1.893f, 19.388f, 2.254f, 20.008f);
                p.cubicTo(2.616f, 20.628f, 3.282f, 21.006f, 4, 21);
                p.lineTo(20, 21);
                p.cubicTo(20.714f, 20.999f, 21.374f, 20.618f, 21.731f, 19.999f);
                p.cubicTo(22.087f, 19.38f, 22.087f, 18.618f, 21.73f, 18);
                p.moveTo(12, 9);
                p.lineTo(12, 13);
                p.moveTo(12, 17);
                p.lineTo(12.01f, 17);
                break;
            case "lock":
                p.addRoundRect(3, 11, 21, 22, 2, 2, Path.Direction.CW);
                p.moveTo(7, 11);
                p.lineTo(7, 7);
                p.cubicTo(7, 4.239f, 9.239f, 2, 12, 2);
                p.cubicTo(14.761f, 2, 17, 4.239f, 17, 7);
                p.lineTo(17, 11);
                break;
            case "eye":
                p.moveTo(2.062f, 12.348f);
                p.cubicTo(1.979f, 12.123f, 1.979f, 11.877f, 2.062f, 11.652f);
                p.cubicTo(3.722f, 7.627f, 7.646f, 5.001f, 12, 5.001f);
                p.cubicTo(16.354f, 5.001f, 20.278f, 7.627f, 21.938f, 11.652f);
                p.cubicTo(22.021f, 11.877f, 22.021f, 12.123f, 21.938f, 12.348f);
                p.cubicTo(20.278f, 16.373f, 16.354f, 18.999f, 12, 18.999f);
                p.cubicTo(7.646f, 18.999f, 3.722f, 16.373f, 2.062f, 12.348f);
                p.addCircle(12, 12, 3, Path.Direction.CW);
                break;
            case "folder":
                p.moveTo(20, 20);
                p.cubicTo(21.105f, 20, 22, 19.105f, 22, 18);
                p.lineTo(22, 8);
                p.cubicTo(22, 6.895f, 21.105f, 6, 20, 6);
                p.lineTo(12.1f, 6);
                p.cubicTo(11.42f, 6.007f, 10.784f, 5.668f, 10.41f, 5.1f);
                p.lineTo(9.6f, 3.9f);
                p.cubicTo(9.23f, 3.338f, 8.603f, 3, 7.93f, 3);
                p.lineTo(4, 3);
                p.cubicTo(2.895f, 3, 2, 3.895f, 2, 5);
                p.lineTo(2, 18);
                p.cubicTo(2, 19.105f, 2.895f, 20, 4, 20);
                p.lineTo(20, 20);
                p.close();
                break;
            case "list":
                p.moveTo(3, 12);
                p.lineTo(3.01f, 12);
                p.moveTo(3, 18);
                p.lineTo(3.01f, 18);
                p.moveTo(3, 6);
                p.lineTo(3.01f, 6);
                p.moveTo(8, 12);
                p.lineTo(21, 12);
                p.moveTo(8, 18);
                p.lineTo(21, 18);
                p.moveTo(8, 6);
                p.lineTo(21, 6);
                break;
            case "chart":
                p.moveTo(18, 20);
                p.lineTo(18, 10);
                p.moveTo(12, 20);
                p.lineTo(12, 4);
                p.moveTo(6, 20);
                p.lineTo(6, 14);
                break;
            case "sliders":
                p.moveTo(21, 4);
                p.lineTo(14, 4);
                p.moveTo(10, 4);
                p.lineTo(3, 4);
                p.moveTo(21, 12);
                p.lineTo(12, 12);
                p.moveTo(8, 12);
                p.lineTo(3, 12);
                p.moveTo(21, 20);
                p.lineTo(16, 20);
                p.moveTo(12, 20);
                p.lineTo(3, 20);
                p.moveTo(14, 2);
                p.lineTo(14, 6);
                p.moveTo(8, 10);
                p.lineTo(8, 14);
                p.moveTo(16, 18);
                p.lineTo(16, 22);
                break;
            case "info":
            default:
                p.addCircle(12, 12, 10, Path.Direction.CW);
                p.moveTo(12, 16);
                p.lineTo(12, 12);
                p.moveTo(12, 8);
                p.lineTo(12.01f, 8);
                break;
            case "wifi-off":
                p.moveTo(12, 20);
                p.lineTo(12.01f, 20);
                p.moveTo(8.5f, 16.429f);
                p.cubicTo(10.444f, 14.523f, 13.556f, 14.523f, 15.5f, 16.429f);
                p.moveTo(5, 12.859f);
                p.cubicTo(6.418f, 11.469f, 8.218f, 10.532f, 10.17f, 10.169f);
                p.moveTo(19, 12.859f);
                p.cubicTo(18.398f, 12.269f, 17.724f, 11.757f, 16.993f, 11.336f);
                p.moveTo(2, 8.82f);
                p.cubicTo(3.237f, 7.714f, 4.648f, 6.821f, 6.177f, 6.177f);
                p.moveTo(22, 8.82f);
                p.cubicTo(18.917f, 6.063f, 14.833f, 4.701f, 10.712f, 5.056f);
                p.moveTo(2, 2);
                p.lineTo(22, 22);
                break;
            case "menu":
                p.moveTo(4, 12);
                p.lineTo(20, 12);
                p.moveTo(4, 6);
                p.lineTo(20, 6);
                p.moveTo(4, 18);
                p.lineTo(20, 18);
                break;
            case "chevron-down":
                p.moveTo(6, 9);
                p.lineTo(12, 15);
                p.lineTo(18, 9);
                break;
            case "check-circle":
                p.addCircle(12, 12, 10, Path.Direction.CW);
                p.moveTo(9, 12);
                p.lineTo(11, 14);
                p.lineTo(15, 10);
                break;
            case "search-check":
                p.moveTo(8, 11);
                p.lineTo(10, 13);
                p.lineTo(14, 9);
                p.addCircle(11, 11, 8, Path.Direction.CW);
                p.moveTo(21, 21);
                p.lineTo(16.7f, 16.7f);
                break;
            case "arrow-down":
                p.moveTo(12, 5);
                p.lineTo(12, 19);
                p.moveTo(19, 12);
                p.lineTo(12, 19);
                p.lineTo(5, 12);
                break;
            case "arrow-up":
                p.moveTo(5, 12);
                p.lineTo(12, 5);
                p.lineTo(19, 12);
                p.moveTo(12, 19);
                p.lineTo(12, 5);
                break;
            case "chevron-left":
                p.moveTo(15, 18);
                p.lineTo(9, 12);
                p.lineTo(15, 6);
                break;
            case "chevron-up":
                p.moveTo(18, 15);
                p.lineTo(12, 9);
                p.lineTo(6, 15);
                break;
            case "bookmark":
                p.moveTo(19, 21);
                p.lineTo(12, 17);
                p.lineTo(5, 21);
                p.lineTo(5, 5);
                p.cubicTo(5, 3.895f, 5.895f, 3, 7, 3);
                p.lineTo(17, 3);
                p.cubicTo(18.105f, 3, 19, 3.895f, 19, 5);
                p.lineTo(19, 21);
                p.close();
                break;
            case "bookmark-check":
                p.moveTo(19, 21);
                p.lineTo(12, 17);
                p.lineTo(5, 21);
                p.lineTo(5, 5);
                p.cubicTo(5, 3.895f, 5.895f, 3, 7, 3);
                p.lineTo(17, 3);
                p.cubicTo(18.105f, 3, 19, 3.895f, 19, 5);
                p.lineTo(19, 21);
                p.close();
                p.moveTo(9, 10);
                p.lineTo(11, 12);
                p.lineTo(15, 8);
                break;
            case "heart":
                p.moveTo(19, 14);
                p.cubicTo(20.49f, 12.54f, 22, 10.79f, 22, 8.5f);
                p.cubicTo(22, 5.462f, 19.538f, 3, 16.5f, 3);
                p.cubicTo(14.74f, 3, 13.5f, 3.5f, 12, 5);
                p.cubicTo(10.5f, 3.5f, 9.26f, 3, 7.5f, 3);
                p.cubicTo(4.462f, 3, 2, 5.462f, 2, 8.5f);
                p.cubicTo(2, 10.8f, 3.5f, 12.55f, 5, 14);
                p.lineTo(12, 21);
                p.lineTo(19, 14);
                p.close();
                break;
            case "pencil":
                p.moveTo(21.174f, 6.812f);
                p.cubicTo(22.275f, 5.711f, 22.275f, 3.926f, 21.174f, 2.826f);
                p.cubicTo(20.074f, 1.725f, 18.289f, 1.724f, 17.188f, 2.825f);
                p.lineTo(3.842f, 16.174f);
                p.cubicTo(3.61f, 16.406f, 3.438f, 16.691f, 3.342f, 17.004f);
                p.lineTo(2.021f, 21.356f);
                p.cubicTo(1.968f, 21.532f, 2.017f, 21.723f, 2.147f, 21.853f);
                p.cubicTo(2.277f, 21.983f, 2.468f, 22.031f, 2.644f, 21.978f);
                p.lineTo(6.997f, 20.658f);
                p.cubicTo(7.31f, 20.563f, 7.595f, 20.392f, 7.827f, 20.161f);
                p.lineTo(21.174f, 6.812f);
                p.close();
                p.moveTo(15, 5);
                p.lineTo(19, 9);
                break;
            case "maximize":
                p.moveTo(8, 3);
                p.lineTo(5, 3);
                p.cubicTo(3.895f, 3, 3, 3.895f, 3, 5);
                p.lineTo(3, 8);
                p.moveTo(21, 8);
                p.lineTo(21, 5);
                p.cubicTo(21, 3.895f, 20.105f, 3, 19, 3);
                p.lineTo(16, 3);
                p.moveTo(3, 16);
                p.lineTo(3, 19);
                p.cubicTo(3, 20.105f, 3.895f, 21, 5, 21);
                p.lineTo(8, 21);
                p.moveTo(16, 21);
                p.lineTo(19, 21);
                p.cubicTo(20.105f, 21, 21, 20.105f, 21, 19);
                p.lineTo(21, 16);
                break;
            case "minimize":
                p.moveTo(8, 3);
                p.lineTo(8, 6);
                p.cubicTo(8, 7.105f, 7.105f, 8, 6, 8);
                p.lineTo(3, 8);
                p.moveTo(21, 8);
                p.lineTo(18, 8);
                p.cubicTo(16.895f, 8, 16, 7.105f, 16, 6);
                p.lineTo(16, 3);
                p.moveTo(3, 16);
                p.lineTo(6, 16);
                p.cubicTo(7.105f, 16, 8, 16.895f, 8, 18);
                p.lineTo(8, 21);
                p.moveTo(16, 21);
                p.lineTo(16, 18);
                p.cubicTo(16, 16.895f, 16.895f, 16, 18, 16);
                p.lineTo(21, 16);
                break;
            case "circle-x":
                p.addCircle(12, 12, 10, Path.Direction.CW);
                p.moveTo(15, 9);
                p.lineTo(9, 15);
                p.moveTo(9, 9);
                p.lineTo(15, 15);
                break;
            case "circle-plus":
                p.addCircle(12, 12, 10, Path.Direction.CW);
                p.moveTo(8, 12);
                p.lineTo(16, 12);
                p.moveTo(12, 8);
                p.lineTo(12, 16);
                break;
            case "share":
                p.moveTo(4, 12);
                p.lineTo(4, 20);
                p.cubicTo(4, 21.105f, 4.895f, 22, 6, 22);
                p.lineTo(18, 22);
                p.cubicTo(19.105f, 22, 20, 21.105f, 20, 20);
                p.lineTo(20, 12);
                p.moveTo(16, 6);
                p.lineTo(12, 2);
                p.lineTo(8, 6);
                p.moveTo(12, 2);
                p.lineTo(12, 15);
                break;
            case "share-2":
                p.addCircle(18, 5, 3, Path.Direction.CW);
                p.addCircle(6, 12, 3, Path.Direction.CW);
                p.addCircle(18, 19, 3, Path.Direction.CW);
                p.moveTo(8.59f, 13.51f);
                p.lineTo(15.42f, 17.49f);
                p.moveTo(15.41f, 6.51f);
                p.lineTo(8.59f, 10.49f);
                break;
            case "save":
                p.moveTo(15.2f, 3);
                p.cubicTo(15.728f, 3.008f, 16.231f, 3.223f, 16.6f, 3.6f);
                p.lineTo(20.4f, 7.4f);
                p.cubicTo(20.777f, 7.769f, 20.992f, 8.272f, 21, 8.8f);
                p.lineTo(21, 19);
                p.cubicTo(21, 20.105f, 20.105f, 21, 19, 21);
                p.lineTo(5, 21);
                p.cubicTo(3.895f, 21, 3, 20.105f, 3, 19);
                p.lineTo(3, 5);
                p.cubicTo(3, 3.895f, 3.895f, 3, 5, 3);
                p.lineTo(15.2f, 3);
                p.close();
                p.moveTo(17, 21);
                p.lineTo(17, 14);
                p.cubicTo(17, 13.448f, 16.552f, 13, 16, 13);
                p.lineTo(8, 13);
                p.cubicTo(7.448f, 13, 7, 13.448f, 7, 14);
                p.lineTo(7, 21);
                p.moveTo(7, 3);
                p.lineTo(7, 7);
                p.cubicTo(7, 7.552f, 7.448f, 8, 8, 8);
                p.lineTo(15, 8);
                break;
            case "link":
                p.moveTo(10, 13);
                p.cubicTo(10.869f, 14.162f, 12.2f, 14.889f, 13.647f, 14.992f);
                p.cubicTo(15.094f, 15.096f, 16.514f, 14.566f, 17.54f, 13.54f);
                p.lineTo(20.54f, 10.54f);
                p.cubicTo(22.435f, 8.578f, 22.408f, 5.46f, 20.479f, 3.531f);
                p.cubicTo(18.55f, 1.602f, 15.432f, 1.575f, 13.47f, 3.47f);
                p.lineTo(11.75f, 5.18f);
                p.moveTo(14, 11);
                p.cubicTo(13.131f, 9.838f, 11.8f, 9.111f, 10.353f, 9.008f);
                p.cubicTo(8.906f, 8.904f, 7.486f, 9.434f, 6.46f, 10.46f);
                p.lineTo(3.46f, 13.46f);
                p.cubicTo(1.565f, 15.422f, 1.592f, 18.54f, 3.521f, 20.469f);
                p.cubicTo(5.45f, 22.398f, 8.568f, 22.425f, 10.53f, 20.53f);
                p.lineTo(12.24f, 18.82f);
                break;
            case "toggle-left":
                p.addRoundRect(2, 6, 22, 18, 6, 6, Path.Direction.CW);
                p.addCircle(8, 12, 2, Path.Direction.CW);
                break;
            case "palette":
                p.addCircle(13.5f, 6.5f, 0.5f, Path.Direction.CW);
                p.addCircle(17.5f, 10.5f, 0.5f, Path.Direction.CW);
                p.addCircle(8.5f, 7.5f, 0.5f, Path.Direction.CW);
                p.addCircle(6.5f, 12.5f, 0.5f, Path.Direction.CW);
                p.moveTo(12, 2);
                p.cubicTo(6.5f, 2, 2, 6.5f, 2, 12);
                p.cubicTo(2, 17.5f, 6.5f, 22, 12, 22);
                p.cubicTo(12.926f, 22, 13.648f, 21.254f, 13.648f, 20.312f);
                p.cubicTo(13.648f, 19.875f, 13.468f, 19.477f, 13.211f, 19.187f);
                p.cubicTo(12.921f, 18.898f, 12.773f, 18.535f, 12.773f, 18.062f);
                p.cubicTo(12.765f, 17.617f, 12.939f, 17.189f, 13.253f, 16.874f);
                p.cubicTo(13.568f, 16.56f, 13.996f, 16.386f, 14.441f, 16.394f);
                p.lineTo(16.437f, 16.394f);
                p.cubicTo(19.488f, 16.394f, 21.992f, 13.891f, 21.992f, 10.84f);
                p.cubicTo(21.965f, 6.012f, 17.461f, 2, 12, 2);
                p.close();
                break;
            case "circle-dot":
                p.addCircle(12, 12, 10, Path.Direction.CW);
                p.addCircle(12, 12, 1, Path.Direction.CW);
                break;
            case "rotate-ccw":
                p.moveTo(3, 12);
                p.cubicTo(3, 16.971f, 7.029f, 21, 12, 21);
                p.cubicTo(16.971f, 21, 21, 16.971f, 21, 12);
                p.cubicTo(21, 7.029f, 16.971f, 3, 12, 3);
                p.cubicTo(9.484f, 3.009f, 7.069f, 3.991f, 5.26f, 5.74f);
                p.lineTo(3, 8);
                p.moveTo(3, 3);
                p.lineTo(3, 8);
                p.lineTo(8, 8);
                break;
            case "ellipsis":
                p.addCircle(12, 12, 1, Path.Direction.CW);
                p.addCircle(19, 12, 1, Path.Direction.CW);
                p.addCircle(5, 12, 1, Path.Direction.CW);
                break;
            case "loader":
                p.moveTo(12, 2);
                p.lineTo(12, 6);
                p.moveTo(16.2f, 7.8f);
                p.lineTo(19.1f, 4.9f);
                p.moveTo(18, 12);
                p.lineTo(22, 12);
                p.moveTo(16.2f, 16.2f);
                p.lineTo(19.1f, 19.1f);
                p.moveTo(12, 18);
                p.lineTo(12, 22);
                p.moveTo(4.9f, 19.1f);
                p.lineTo(7.8f, 16.2f);
                p.moveTo(2, 12);
                p.lineTo(6, 12);
                p.moveTo(4.9f, 4.9f);
                p.lineTo(7.8f, 7.8f);
                break;
            case "pin":
                p.moveTo(12, 17);
                p.lineTo(12, 22);
                p.moveTo(9, 10.76f);
                p.cubicTo(9, 11.519f, 8.57f, 12.212f, 7.89f, 12.55f);
                p.lineTo(6.11f, 13.45f);
                p.cubicTo(5.43f, 13.788f, 5, 14.481f, 5, 15.24f);
                p.lineTo(5, 16);
                p.cubicTo(5, 16.552f, 5.448f, 17, 6, 17);
                p.lineTo(18, 17);
                p.cubicTo(18.552f, 17, 19, 16.552f, 19, 16);
                p.lineTo(19, 15.24f);
                p.cubicTo(19, 14.481f, 18.57f, 13.788f, 17.89f, 13.45f);
                p.lineTo(16.11f, 12.55f);
                p.cubicTo(15.43f, 12.212f, 15, 11.519f, 15, 10.76f);
                p.lineTo(15, 7);
                p.cubicTo(15, 6.448f, 15.448f, 6, 16, 6);
                p.cubicTo(17.105f, 6, 18, 5.105f, 18, 4);
                p.cubicTo(18, 2.895f, 17.105f, 2, 16, 2);
                p.lineTo(8, 2);
                p.cubicTo(6.895f, 2, 6, 2.895f, 6, 4);
                p.cubicTo(6, 5.105f, 6.895f, 6, 8, 6);
                p.cubicTo(8.552f, 6, 9, 6.448f, 9, 7);
                p.lineTo(9, 10.76f);
                p.close();
                break;
            case "database":
                p.addOval(3, 2, 21, 8, Path.Direction.CW);
                p.moveTo(3, 5);
                p.lineTo(3, 19);
                p.cubicTo(3, 20.657f, 7.029f, 22, 12, 22);
                p.cubicTo(16.971f, 22, 21, 20.657f, 21, 19);
                p.lineTo(21, 5);
                p.moveTo(3, 12);
                p.cubicTo(3, 13.657f, 7.029f, 15, 12, 15);
                p.cubicTo(16.971f, 15, 21, 13.657f, 21, 12);
                break;
            case "shield-check":
                p.moveTo(20, 13);
                p.cubicTo(20, 18, 16.5f, 20.5f, 12.34f, 21.95f);
                p.cubicTo(12.122f, 22.024f, 11.886f, 22.02f, 11.67f, 21.94f);
                p.cubicTo(7.5f, 20.5f, 4, 18, 4, 13);
                p.lineTo(4, 6);
                p.cubicTo(4, 5.448f, 4.448f, 5, 5, 5);
                p.cubicTo(7, 5, 9.5f, 3.8f, 11.24f, 2.28f);
                p.cubicTo(11.678f, 1.906f, 12.322f, 1.906f, 12.76f, 2.28f);
                p.cubicTo(14.51f, 3.81f, 17, 5, 19, 5);
                p.cubicTo(19.552f, 5, 20, 5.448f, 20, 6);
                p.lineTo(20, 13);
                p.close();
                p.moveTo(9, 12);
                p.lineTo(11, 14);
                p.lineTo(15, 10);
                break;
            case "check-check":
                p.moveTo(18, 6);
                p.lineTo(7, 17);
                p.lineTo(2, 12);
                p.moveTo(22, 10);
                p.lineTo(14.5f, 17.5f);
                p.lineTo(13, 16);
                break;
            case "inbox":
                p.moveTo(22, 12);
                p.lineTo(16, 12);
                p.lineTo(14, 15);
                p.lineTo(10, 15);
                p.lineTo(8, 12);
                p.lineTo(2, 12);
                p.moveTo(5.45f, 5.11f);
                p.lineTo(2, 12);
                p.lineTo(2, 18);
                p.cubicTo(2, 19.105f, 2.895f, 20, 4, 20);
                p.lineTo(20, 20);
                p.cubicTo(21.105f, 20, 22, 19.105f, 22, 18);
                p.lineTo(22, 12);
                p.lineTo(18.55f, 5.11f);
                p.cubicTo(18.212f, 4.43f, 17.519f, 4, 16.76f, 4);
                p.lineTo(7.24f, 4);
                p.cubicTo(6.481f, 4, 5.788f, 4.43f, 5.45f, 5.11f);
                p.close();
                break;
            case "file-text":
                p.moveTo(15, 2);
                p.lineTo(6, 2);
                p.cubicTo(4.895f, 2, 4, 2.895f, 4, 4);
                p.lineTo(4, 20);
                p.cubicTo(4, 21.105f, 4.895f, 22, 6, 22);
                p.lineTo(18, 22);
                p.cubicTo(19.105f, 22, 20, 21.105f, 20, 20);
                p.lineTo(20, 7);
                p.lineTo(15, 2);
                p.close();
                p.moveTo(14, 2);
                p.lineTo(14, 6);
                p.cubicTo(14, 7.105f, 14.895f, 8, 16, 8);
                p.lineTo(20, 8);
                p.moveTo(10, 9);
                p.lineTo(8, 9);
                p.moveTo(16, 13);
                p.lineTo(8, 13);
                p.moveTo(16, 17);
                p.lineTo(8, 17);
                break;
            case "user":
                p.moveTo(19, 21);
                p.lineTo(19, 19);
                p.cubicTo(19, 16.791f, 17.209f, 15, 15, 15);
                p.lineTo(9, 15);
                p.cubicTo(6.791f, 15, 5, 16.791f, 5, 19);
                p.lineTo(5, 21);
                p.addCircle(12, 7, 4, Path.Direction.CW);
                break;
            case "user-round":
                p.addCircle(12, 8, 5, Path.Direction.CW);
                p.moveTo(20, 21);
                p.cubicTo(20, 16.582f, 16.418f, 13, 12, 13);
                p.cubicTo(7.582f, 13, 4, 16.582f, 4, 21);
                break;
            case "bell":
                p.moveTo(6, 8);
                p.cubicTo(6, 4.686f, 8.686f, 2, 12, 2);
                p.cubicTo(15.314f, 2, 18, 4.686f, 18, 8);
                p.cubicTo(18, 15, 21, 17, 21, 17);
                p.lineTo(3, 17);
                p.cubicTo(3, 17, 6, 15, 6, 8);
                p.moveTo(10.3f, 21);
                p.cubicTo(10.641f, 21.62f, 11.292f, 22.005f, 12, 22.005f);
                p.cubicTo(12.708f, 22.005f, 13.359f, 21.62f, 13.7f, 21);
                break;
            case "laptop":
                p.moveTo(20, 16);
                p.lineTo(20, 7);
                p.cubicTo(20, 5.895f, 19.105f, 5, 18, 5);
                p.lineTo(6, 5);
                p.cubicTo(4.895f, 5, 4, 5.895f, 4, 7);
                p.lineTo(4, 16);
                p.moveTo(20, 16);
                p.lineTo(4, 16);
                p.moveTo(20, 16);
                p.lineTo(21.28f, 18.55f);
                p.cubicTo(21.437f, 18.861f, 21.42f, 19.231f, 21.237f, 19.527f);
                p.cubicTo(21.053f, 19.823f, 20.728f, 20.002f, 20.38f, 20);
                p.lineTo(3.62f, 20);
                p.cubicTo(3.272f, 20.002f, 2.947f, 19.823f, 2.763f, 19.527f);
                p.cubicTo(2.58f, 19.231f, 2.563f, 18.861f, 2.72f, 18.55f);
                p.lineTo(4, 16);
                break;
            case "scan-line":
                p.moveTo(3, 7);
                p.lineTo(3, 5);
                p.cubicTo(3, 3.895f, 3.895f, 3, 5, 3);
                p.lineTo(7, 3);
                p.moveTo(17, 3);
                p.lineTo(19, 3);
                p.cubicTo(20.105f, 3, 21, 3.895f, 21, 5);
                p.lineTo(21, 7);
                p.moveTo(21, 17);
                p.lineTo(21, 19);
                p.cubicTo(21, 20.105f, 20.105f, 21, 19, 21);
                p.lineTo(17, 21);
                p.moveTo(7, 21);
                p.lineTo(5, 21);
                p.cubicTo(3.895f, 21, 3, 20.105f, 3, 19);
                p.lineTo(3, 17);
                p.moveTo(7, 12);
                p.lineTo(17, 12);
                break;
            case "qr-code":
                p.addRoundRect(3, 3, 8, 8, 1, 1, Path.Direction.CW);
                p.addRoundRect(16, 3, 21, 8, 1, 1, Path.Direction.CW);
                p.addRoundRect(3, 16, 8, 21, 1, 1, Path.Direction.CW);
                p.moveTo(21, 16);
                p.lineTo(18, 16);
                p.cubicTo(16.895f, 16, 16, 16.895f, 16, 18);
                p.lineTo(16, 21);
                p.moveTo(21, 21);
                p.lineTo(21, 21.01f);
                p.moveTo(12, 7);
                p.lineTo(12, 10);
                p.cubicTo(12, 11.105f, 11.105f, 12, 10, 12);
                p.lineTo(7, 12);
                p.moveTo(3, 12);
                p.lineTo(3.01f, 12);
                p.moveTo(12, 3);
                p.lineTo(12.01f, 3);
                p.moveTo(12, 16);
                p.lineTo(12, 16.01f);
                p.moveTo(16, 12);
                p.lineTo(17, 12);
                p.moveTo(21, 12);
                p.lineTo(21, 12.01f);
                p.moveTo(12, 21);
                p.lineTo(12, 20);
                break;
            case "file-down":
                p.moveTo(15, 2);
                p.lineTo(6, 2);
                p.cubicTo(4.895f, 2, 4, 2.895f, 4, 4);
                p.lineTo(4, 20);
                p.cubicTo(4, 21.105f, 4.895f, 22, 6, 22);
                p.lineTo(18, 22);
                p.cubicTo(19.105f, 22, 20, 21.105f, 20, 20);
                p.lineTo(20, 7);
                p.lineTo(15, 2);
                p.close();
                p.moveTo(14, 2);
                p.lineTo(14, 6);
                p.cubicTo(14, 7.105f, 14.895f, 8, 16, 8);
                p.lineTo(20, 8);
                p.moveTo(12, 18);
                p.lineTo(12, 12);
                p.moveTo(9, 15);
                p.lineTo(12, 18);
                p.lineTo(15, 15);
                break;
            case "layout-grid":
                p.addRoundRect(3, 3, 10, 10, 1, 1, Path.Direction.CW);
                p.addRoundRect(14, 3, 21, 10, 1, 1, Path.Direction.CW);
                p.addRoundRect(14, 14, 21, 21, 1, 1, Path.Direction.CW);
                p.addRoundRect(3, 14, 10, 21, 1, 1, Path.Direction.CW);
                break;
            case "book-open":
                p.moveTo(12, 7);
                p.lineTo(12, 21);
                p.moveTo(3, 18);
                p.cubicTo(2.448f, 18, 2, 17.552f, 2, 17);
                p.lineTo(2, 4);
                p.cubicTo(2, 3.448f, 2.448f, 3, 3, 3);
                p.lineTo(8, 3);
                p.cubicTo(10.209f, 3, 12, 4.791f, 12, 7);
                p.cubicTo(12, 4.791f, 13.791f, 3, 16, 3);
                p.lineTo(21, 3);
                p.cubicTo(21.552f, 3, 22, 3.448f, 22, 4);
                p.lineTo(22, 17);
                p.cubicTo(22, 17.552f, 21.552f, 18, 21, 18);
                p.lineTo(15, 18);
                p.cubicTo(13.343f, 18, 12, 19.343f, 12, 21);
                p.cubicTo(12, 19.343f, 10.657f, 18, 9, 18);
                p.lineTo(3, 18);
                p.close();
                break;
            case "grip-vertical":
                p.addCircle(9, 12, 1, Path.Direction.CW);
                p.addCircle(9, 5, 1, Path.Direction.CW);
                p.addCircle(9, 19, 1, Path.Direction.CW);
                p.addCircle(15, 12, 1, Path.Direction.CW);
                p.addCircle(15, 5, 1, Path.Direction.CW);
                p.addCircle(15, 19, 1, Path.Direction.CW);
                break;
            case "clipboard":
                p.addRoundRect(8, 2, 16, 6, 1, 1, Path.Direction.CW);
                p.moveTo(16, 4);
                p.lineTo(18, 4);
                p.cubicTo(19.105f, 4, 20, 4.895f, 20, 6);
                p.lineTo(20, 20);
                p.cubicTo(20, 21.105f, 19.105f, 22, 18, 22);
                p.lineTo(6, 22);
                p.cubicTo(4.895f, 22, 4, 21.105f, 4, 20);
                p.lineTo(4, 6);
                p.cubicTo(4, 4.895f, 4.895f, 4, 6, 4);
                p.lineTo(8, 4);
                break;
            case "clipboard-check":
                p.addRoundRect(8, 2, 16, 6, 1, 1, Path.Direction.CW);
                p.moveTo(16, 4);
                p.lineTo(18, 4);
                p.cubicTo(19.105f, 4, 20, 4.895f, 20, 6);
                p.lineTo(20, 20);
                p.cubicTo(20, 21.105f, 19.105f, 22, 18, 22);
                p.lineTo(6, 22);
                p.cubicTo(4.895f, 22, 4, 21.105f, 4, 20);
                p.lineTo(4, 6);
                p.cubicTo(4, 4.895f, 4.895f, 4, 6, 4);
                p.lineTo(8, 4);
                p.moveTo(9, 14);
                p.lineTo(11, 16);
                p.lineTo(15, 12);
                break;
            case "ban":
                p.addCircle(12, 12, 10, Path.Direction.CW);
                p.moveTo(4.9f, 4.9f);
                p.lineTo(19.1f, 19.1f);
                break;
            case "send":
                p.moveTo(14.536f, 21.686f);
                p.cubicTo(14.614f, 21.88f, 14.804f, 22.005f, 15.013f, 22);
                p.cubicTo(15.222f, 21.994f, 15.405f, 21.86f, 15.473f, 21.662f);
                p.lineTo(21.973f, 2.662f);
                p.cubicTo(22.038f, 2.481f, 21.993f, 2.279f, 21.857f, 2.143f);
                p.cubicTo(21.721f, 2.007f, 21.519f, 1.962f, 21.338f, 2.027f);
                p.lineTo(2.338f, 8.527f);
                p.cubicTo(2.14f, 8.595f, 2.006f, 8.778f, 2, 8.987f);
                p.cubicTo(1.995f, 9.196f, 2.12f, 9.386f, 2.314f, 9.464f);
                p.lineTo(10.244f, 12.644f);
                p.cubicTo(10.751f, 12.847f, 11.152f, 13.248f, 11.356f, 13.754f);
                p.lineTo(14.536f, 21.686f);
                p.close();
                p.moveTo(21.854f, 2.147f);
                p.lineTo(10.914f, 13.086f);
                break;
            case "move-right":
                p.moveTo(18, 8);
                p.lineTo(22, 12);
                p.lineTo(18, 16);
                p.moveTo(2, 12);
                p.lineTo(22, 12);
                break;
            case "mouse-pointer-click":
                p.moveTo(14, 4.1f);
                p.lineTo(12, 6);
                p.moveTo(5.1f, 8);
                p.lineTo(2.2f, 7.2f);
                p.moveTo(6, 12);
                p.lineTo(4.1f, 14);
                p.moveTo(7.2f, 2.2f);
                p.lineTo(8, 5.1f);
                p.moveTo(9.037f, 9.69f);
                p.cubicTo(8.958f, 9.503f, 9, 9.287f, 9.143f, 9.143f);
                p.cubicTo(9.287f, 9, 9.503f, 8.958f, 9.69f, 9.037f);
                p.lineTo(20.69f, 13.537f);
                p.cubicTo(20.891f, 13.619f, 21.016f, 13.822f, 20.999f, 14.038f);
                p.cubicTo(20.982f, 14.255f, 20.827f, 14.436f, 20.616f, 14.486f);
                p.lineTo(16.267f, 15.527f);
                p.cubicTo(15.901f, 15.614f, 15.615f, 15.9f, 15.527f, 16.266f);
                p.lineTo(14.487f, 20.616f);
                p.cubicTo(14.437f, 20.828f, 14.256f, 20.983f, 14.039f, 21);
                p.cubicTo(13.822f, 21.017f, 13.619f, 20.892f, 13.537f, 20.69f);
                p.lineTo(9.037f, 9.69f);
                p.close();
                break;
            case "site-google":
                p.moveTo(12.48f, 10.92f);
                p.lineTo(12.48f, 14.2f);
                p.lineTo(20.32f, 14.2f);
                p.cubicTo(20.08f, 16.04f, 19.467f, 17.387f, 18.533f, 18.333f);
                p.cubicTo(17.386f, 19.48f, 15.6f, 20.733f, 12.48f, 20.733f);
                p.cubicTo(7.653f, 20.733f, 3.88f, 16.84f, 3.88f, 12.013f);
                p.cubicTo(3.88f, 7.186f, 7.653f, 3.293f, 12.48f, 3.293f);
                p.cubicTo(15.08f, 3.293f, 16.987f, 4.32f, 18.387f, 5.64f);
                p.lineTo(20.694f, 3.333f);
                p.cubicTo(18.747f, 1.44f, 16.133f, 0, 12.48f, 0);
                p.cubicTo(5.867f, 0, 0.307f, 5.387f, 0.307f, 12);
                p.cubicTo(0.307f, 18.613f, 5.867f, 24, 12.48f, 24);
                p.cubicTo(16.053f, 24, 18.747f, 22.827f, 20.853f, 20.64f);
                p.cubicTo(23.013f, 18.48f, 23.693f, 15.427f, 23.693f, 12.973f);
                p.cubicTo(23.693f, 12.213f, 23.64f, 11.506f, 23.52f, 10.92f);
                p.lineTo(12.48f, 10.92f);
                p.lineTo(12.48f, 10.92f);
                p.close();
                break;
            case "site-x":
                p.moveTo(18.901f, 1.153f);
                p.lineTo(22.581f, 1.153f);
                p.lineTo(14.541f, 10.343f);
                p.lineTo(24, 22.846f);
                p.lineTo(16.594f, 22.846f);
                p.lineTo(10.794f, 15.262f);
                p.lineTo(4.156f, 22.846f);
                p.lineTo(0.474f, 22.846f);
                p.lineTo(9.074f, 13.016f);
                p.lineTo(0, 1.154f);
                p.lineTo(7.594f, 1.154f);
                p.lineTo(12.837f, 8.086f);
                p.lineTo(18.901f, 1.153f);
                p.close();
                p.moveTo(17.61f, 20.644f);
                p.lineTo(19.649f, 20.644f);
                p.lineTo(6.486f, 3.24f);
                p.lineTo(4.298f, 3.24f);
                p.lineTo(17.61f, 20.644f);
                p.close();
                break;
            case "site-youtube":
                p.moveTo(23.498f, 6.186f);
                p.cubicTo(23.222f, 5.147f, 22.414f, 4.333f, 21.376f, 4.05f);
                p.cubicTo(19.505f, 3.545f, 12, 3.545f, 12, 3.545f);
                p.cubicTo(12, 3.545f, 4.495f, 3.545f, 2.623f, 4.05f);
                p.cubicTo(1.586f, 4.333f, 0.778f, 5.147f, 0.502f, 6.186f);
                p.cubicTo(0, 8.07f, 0, 12, 0, 12);
                p.cubicTo(0, 12, 0, 15.93f, 0.502f, 17.814f);
                p.cubicTo(0.778f, 18.853f, 1.586f, 19.667f, 2.624f, 19.95f);
                p.cubicTo(4.495f, 20.455f, 12, 20.455f, 12, 20.455f);
                p.cubicTo(12, 20.455f, 19.505f, 20.455f, 21.377f, 19.95f);
                p.cubicTo(22.415f, 19.667f, 23.223f, 18.854f, 23.499f, 17.814f);
                p.cubicTo(24, 15.93f, 24, 12, 24, 12);
                p.cubicTo(24, 12, 24, 8.07f, 23.498f, 6.186f);
                p.close();
                p.moveTo(9.545f, 15.568f);
                p.lineTo(9.545f, 8.432f);
                p.lineTo(15.818f, 12);
                p.lineTo(9.545f, 15.568f);
                p.close();
                break;
            case "site-tiktok":
                p.moveTo(12.525f, 0.02f);
                p.cubicTo(13.835f, 0, 15.135f, 0.01f, 16.435f, 0);
                p.cubicTo(16.515f, 1.53f, 17.065f, 3.09f, 18.185f, 4.17f);
                p.cubicTo(19.305f, 5.28f, 20.885f, 5.79f, 22.425f, 5.96f);
                p.lineTo(22.425f, 9.99f);
                p.cubicTo(20.985f, 9.94f, 19.535f, 9.64f, 18.225f, 9.02f);
                p.cubicTo(17.655f, 8.76f, 17.125f, 8.43f, 16.605f, 8.09f);
                p.cubicTo(16.595f, 11.01f, 16.615f, 13.93f, 16.585f, 16.84f);
                p.cubicTo(16.505f, 18.24f, 16.045f, 19.63f, 15.235f, 20.78f);
                p.cubicTo(13.925f, 22.7f, 11.655f, 23.95f, 9.325f, 23.99f);
                p.cubicTo(7.895f, 24.07f, 6.465f, 23.68f, 5.245f, 22.96f);
                p.cubicTo(3.225f, 21.77f, 1.805f, 19.59f, 1.595f, 17.25f);
                p.cubicTo(1.575f, 16.75f, 1.565f, 16.25f, 1.585f, 15.76f);
                p.cubicTo(1.765f, 13.86f, 2.705f, 12.04f, 4.165f, 10.8f);
                p.cubicTo(5.825f, 9.36f, 8.145f, 8.67f, 10.315f, 9.08f);
                p.cubicTo(10.335f, 10.56f, 10.275f, 12.04f, 10.275f, 13.52f);
                p.cubicTo(9.285f, 13.2f, 8.125f, 13.29f, 7.255f, 13.89f);
                p.cubicTo(6.625f, 14.3f, 6.145f, 14.93f, 5.895f, 15.64f);
                p.cubicTo(5.685f, 16.15f, 5.745f, 16.71f, 5.755f, 17.25f);
                p.cubicTo(5.995f, 18.89f, 7.575f, 20.27f, 9.255f, 20.12f);
                p.cubicTo(10.375f, 20.11f, 11.445f, 19.46f, 12.025f, 18.51f);
                p.cubicTo(12.215f, 18.18f, 12.425f, 17.84f, 12.435f, 17.45f);
                p.cubicTo(12.535f, 15.66f, 12.495f, 13.88f, 12.505f, 12.09f);
                p.cubicTo(12.515f, 8.06f, 12.495f, 4.04f, 12.525f, 0.02f);
                p.lineTo(12.525f, 0.02f);
                p.close();
                break;
            case "site-instagram":
                p.moveTo(7.03f, 0.084f);
                p.cubicTo(5.753f, 0.144f, 4.881f, 0.348f, 4.119f, 0.647f);
                p.cubicTo(3.33f, 0.955f, 2.662f, 1.367f, 1.996f, 2.035f);
                p.cubicTo(1.331f, 2.703f, 0.921f, 3.372f, 0.616f, 4.162f);
                p.cubicTo(0.321f, 4.926f, 0.12f, 5.799f, 0.064f, 7.076f);
                p.cubicTo(0.008f, 8.354f, -0.005f, 8.764f, 0.001f, 12.023f);
                p.cubicTo(0.008f, 15.282f, 0.022f, 15.69f, 0.084f, 16.97f);
                p.cubicTo(0.145f, 18.247f, 0.348f, 19.119f, 0.647f, 19.881f);
                p.cubicTo(0.955f, 20.67f, 1.367f, 21.338f, 2.035f, 22.004f);
                p.cubicTo(2.703f, 22.669f, 3.372f, 23.078f, 4.164f, 23.384f);
                p.cubicTo(4.927f, 23.679f, 5.8f, 23.88f, 7.077f, 23.936f);
                p.cubicTo(8.355f, 23.992f, 8.766f, 24.005f, 12.024f, 23.999f);
                p.cubicTo(15.281f, 23.992f, 15.692f, 23.978f, 16.971f, 23.917f);
                p.cubicTo(18.251f, 23.856f, 19.118f, 23.652f, 19.881f, 23.354f);
                p.cubicTo(20.67f, 23.045f, 21.339f, 22.634f, 22.004f, 21.966f);
                p.cubicTo(22.669f, 21.298f, 23.078f, 20.628f, 23.383f, 19.837f);
                p.cubicTo(23.679f, 19.074f, 23.88f, 18.201f, 23.935f, 16.925f);
                p.cubicTo(23.991f, 15.644f, 24.005f, 15.235f, 23.998f, 11.977f);
                p.cubicTo(23.992f, 8.719f, 23.977f, 8.31f, 23.917f, 7.03f);
                p.cubicTo(23.856f, 5.751f, 23.653f, 4.882f, 23.353f, 4.119f);
                p.cubicTo(23.045f, 3.33f, 22.633f, 2.662f, 21.966f, 1.996f);
                p.cubicTo(21.298f, 1.33f, 20.628f, 0.921f, 19.838f, 0.617f);
                p.cubicTo(19.074f, 0.321f, 18.202f, 0.12f, 16.924f, 0.065f);
                p.cubicTo(15.647f, 0.009f, 15.236f, -0.005f, 11.977f, 0.001f);
                p.cubicTo(8.718f, 0.008f, 8.31f, 0.021f, 7.03f, 0.084f);
                p.moveTo(7.17f, 21.777f);
                p.cubicTo(6, 21.726f, 5.365f, 21.532f, 4.942f, 21.369f);
                p.cubicTo(4.381f, 21.153f, 3.982f, 20.892f, 3.56f, 20.474f);
                p.cubicTo(3.138f, 20.056f, 2.879f, 19.655f, 2.66f, 19.096f);
                p.cubicTo(2.495f, 18.673f, 2.297f, 18.038f, 2.243f, 16.868f);
                p.cubicTo(2.183f, 15.604f, 2.171f, 15.224f, 2.164f, 12.02f);
                p.cubicTo(2.157f, 8.816f, 2.169f, 8.437f, 2.224f, 7.172f);
                p.cubicTo(2.274f, 6.003f, 2.47f, 5.367f, 2.632f, 4.944f);
                p.cubicTo(2.848f, 4.383f, 3.109f, 3.984f, 3.527f, 3.562f);
                p.cubicTo(3.946f, 3.141f, 4.346f, 2.881f, 4.906f, 2.662f);
                p.cubicTo(5.329f, 2.497f, 5.963f, 2.301f, 7.133f, 2.245f);
                p.cubicTo(8.398f, 2.185f, 8.777f, 2.173f, 11.981f, 2.166f);
                p.cubicTo(15.184f, 2.159f, 15.564f, 2.171f, 16.83f, 2.227f);
                p.cubicTo(17.999f, 2.277f, 18.635f, 2.471f, 19.058f, 2.635f);
                p.cubicTo(19.619f, 2.851f, 20.018f, 3.11f, 20.44f, 3.53f);
                p.cubicTo(20.861f, 3.949f, 21.121f, 4.347f, 21.34f, 4.908f);
                p.cubicTo(21.505f, 5.33f, 21.702f, 5.964f, 21.757f, 7.135f);
                p.cubicTo(21.817f, 8.4f, 21.831f, 8.78f, 21.837f, 11.983f);
                p.cubicTo(21.842f, 15.186f, 21.831f, 15.566f, 21.776f, 16.831f);
                p.cubicTo(21.725f, 18.001f, 21.531f, 18.636f, 21.368f, 19.06f);
                p.cubicTo(21.152f, 19.62f, 20.891f, 20.02f, 20.472f, 20.441f);
                p.cubicTo(20.053f, 20.863f, 19.654f, 21.123f, 19.094f, 21.341f);
                p.cubicTo(18.672f, 21.506f, 18.036f, 21.703f, 16.868f, 21.759f);
                p.cubicTo(15.602f, 21.818f, 15.223f, 21.831f, 12.018f, 21.838f);
                p.cubicTo(8.814f, 21.845f, 8.436f, 21.832f, 7.17f, 21.777f);
                p.moveTo(16.953f, 5.586f);
                p.cubicTo(16.954f, 6.382f, 17.6f, 7.025f, 18.396f, 7.024f);
                p.cubicTo(19.191f, 7.023f, 19.835f, 6.377f, 19.833f, 5.581f);
                p.cubicTo(19.831f, 4.786f, 19.185f, 4.142f, 18.39f, 4.144f);
                p.cubicTo(17.595f, 4.146f, 16.952f, 4.791f, 16.953f, 5.586f);
                p.moveTo(5.838f, 12.012f);
                p.cubicTo(5.845f, 15.415f, 8.609f, 18.168f, 12.011f, 18.161f);
                p.cubicTo(15.414f, 18.155f, 18.169f, 15.391f, 18.162f, 11.988f);
                p.cubicTo(18.156f, 8.585f, 15.391f, 5.831f, 11.988f, 5.838f);
                p.cubicTo(8.585f, 5.845f, 5.832f, 8.609f, 5.838f, 12.012f);
                p.moveTo(8, 12.008f);
                p.cubicTo(7.996f, 9.799f, 9.783f, 8.004f, 11.992f, 8);
                p.cubicTo(14.201f, 7.995f, 15.996f, 9.783f, 16, 11.992f);
                p.cubicTo(16.004f, 14.201f, 14.217f, 15.995f, 12.008f, 16);
                p.cubicTo(9.799f, 16.004f, 8.004f, 14.217f, 8, 12.008f);
                break;
            case "site-github":
                p.moveTo(12, 0.297f);
                p.cubicTo(5.37f, 0.297f, 0, 5.67f, 0, 12.297f);
                p.cubicTo(0, 17.6f, 3.438f, 22.097f, 8.205f, 23.682f);
                p.cubicTo(8.805f, 23.795f, 9.025f, 23.424f, 9.025f, 23.105f);
                p.cubicTo(9.025f, 22.82f, 9.015f, 22.065f, 9.01f, 21.065f);
                p.cubicTo(5.672f, 21.789f, 4.968f, 19.455f, 4.968f, 19.455f);
                p.cubicTo(4.422f, 18.07f, 3.633f, 17.7f, 3.633f, 17.7f);
                p.cubicTo(2.546f, 16.956f, 3.717f, 16.971f, 3.717f, 16.971f);
                p.cubicTo(4.922f, 17.055f, 5.555f, 18.207f, 5.555f, 18.207f);
                p.cubicTo(6.625f, 20.042f, 8.364f, 19.512f, 9.05f, 19.205f);
                p.cubicTo(9.158f, 18.429f, 9.467f, 17.9f, 9.81f, 17.6f);
                p.cubicTo(7.145f, 17.3f, 4.344f, 16.268f, 4.344f, 11.67f);
                p.cubicTo(4.344f, 10.36f, 4.809f, 9.29f, 5.579f, 8.45f);
                p.cubicTo(5.444f, 8.147f, 5.039f, 6.927f, 5.684f, 5.274f);
                p.cubicTo(5.684f, 5.274f, 6.689f, 4.952f, 8.984f, 6.504f);
                p.cubicTo(9.944f, 6.237f, 10.964f, 6.105f, 11.984f, 6.099f);
                p.cubicTo(13.004f, 6.105f, 14.024f, 6.237f, 14.984f, 6.504f);
                p.cubicTo(17.264f, 4.952f, 18.269f, 5.274f, 18.269f, 5.274f);
                p.cubicTo(18.914f, 6.927f, 18.509f, 8.147f, 18.389f, 8.45f);
                p.cubicTo(19.154f, 9.29f, 19.619f, 10.36f, 19.619f, 11.67f);
                p.cubicTo(19.619f, 16.28f, 16.814f, 17.295f, 14.144f, 17.59f);
                p.cubicTo(14.564f, 17.95f, 14.954f, 18.686f, 14.954f, 19.81f);
                p.cubicTo(14.954f, 21.416f, 14.939f, 22.706f, 14.939f, 23.096f);
                p.cubicTo(14.939f, 23.411f, 15.149f, 23.786f, 15.764f, 23.666f);
                p.cubicTo(20.565f, 22.092f, 24, 17.592f, 24, 12.297f);
                p.cubicTo(24, 5.67f, 18.627f, 0.297f, 12, 0.297f);
                break;
            case "site-chatgpt":
                p.moveTo(22.282f, 9.821f);
                p.cubicTo(22.825f, 8.186f, 22.637f, 6.397f, 21.766f, 4.91f);
                p.cubicTo(20.457f, 2.632f, 17.826f, 1.46f, 15.256f, 2.01f);
                p.cubicTo(13.808f, 0.4f, 11.611f, -0.317f, 9.492f, 0.131f);
                p.cubicTo(7.373f, 0.579f, 5.653f, 2.123f, 4.981f, 4.182f);
                p.cubicTo(3.293f, 4.528f, 1.836f, 5.585f, 0.983f, 7.082f);
                p.cubicTo(-0.34f, 9.357f, -0.04f, 12.227f, 1.726f, 14.178f);
                p.cubicTo(1.181f, 15.812f, 1.367f, 17.602f, 2.237f, 19.089f);
                p.cubicTo(3.547f, 21.369f, 6.18f, 22.541f, 8.751f, 21.989f);
                p.cubicTo(9.895f, 23.277f, 11.538f, 24.01f, 13.26f, 24);
                p.cubicTo(15.894f, 24.002f, 18.227f, 22.302f, 19.032f, 19.794f);
                p.cubicTo(20.719f, 19.447f, 22.176f, 18.391f, 23.029f, 16.894f);
                p.cubicTo(24.337f, 14.623f, 24.035f, 11.769f, 22.282f, 9.821f);
                p.lineTo(22.282f, 9.821f);
                p.close();
                p.moveTo(13.26f, 22.429f);
                p.cubicTo(12.209f, 22.431f, 11.19f, 22.062f, 10.383f, 21.388f);
                p.lineTo(10.525f, 21.308f);
                p.lineTo(15.304f, 18.55f);
                p.cubicTo(15.546f, 18.408f, 15.695f, 18.149f, 15.696f, 17.869f);
                p.lineTo(15.696f, 11.132f);
                p.lineTo(17.716f, 12.3f);
                p.cubicTo(17.737f, 12.31f, 17.751f, 12.33f, 17.754f, 12.352f);
                p.lineTo(17.754f, 17.935f);
                p.cubicTo(17.749f, 20.415f, 15.74f, 22.424f, 13.26f, 22.429f);
                p.lineTo(13.26f, 22.429f);
                p.close();
                p.moveTo(3.599f, 18.304f);
                p.cubicTo(3.072f, 17.393f, 2.883f, 16.326f, 3.065f, 15.29f);
                p.lineTo(3.207f, 15.375f);
                p.lineTo(7.99f, 18.134f);
                p.cubicTo(8.231f, 18.275f, 8.529f, 18.275f, 8.77f, 18.134f);
                p.lineTo(14.613f, 14.765f);
                p.lineTo(14.613f, 17.097f);
                p.cubicTo(14.612f, 17.122f, 14.6f, 17.145f, 14.58f, 17.159f);
                p.lineTo(9.74f, 19.95f);
                p.cubicTo(7.589f, 21.189f, 4.842f, 20.452f, 3.599f, 18.304f);
                p.lineTo(3.599f, 18.304f);
                p.close();
                p.moveTo(2.341f, 7.896f);
                p.cubicTo(2.872f, 6.979f, 3.71f, 6.281f, 4.706f, 5.923f);
                p.lineTo(4.706f, 11.6f);
                p.cubicTo(4.703f, 11.879f, 4.851f, 12.139f, 5.094f, 12.277f);
                p.lineTo(10.909f, 15.631f);
                p.lineTo(8.889f, 16.799f);
                p.cubicTo(8.866f, 16.811f, 8.84f, 16.811f, 8.818f, 16.799f);
                p.lineTo(3.987f, 14.013f);
                p.cubicTo(1.841f, 12.769f, 1.105f, 10.023f, 2.341f, 7.872f);
                p.lineTo(2.341f, 7.896f);
                p.close();
                p.moveTo(18.937f, 11.751f);
                p.lineTo(13.104f, 8.364f);
                p.lineTo(15.119f, 7.2f);
                p.cubicTo(15.141f, 7.188f, 15.168f, 7.188f, 15.19f, 7.2f);
                p.lineTo(20.02f, 9.991f);
                p.cubicTo(21.528f, 10.861f, 22.398f, 12.523f, 22.253f, 14.258f);
                p.cubicTo(22.108f, 15.993f, 20.975f, 17.488f, 19.344f, 18.096f);
                p.lineTo(19.344f, 12.418f);
                p.cubicTo(19.335f, 12.14f, 19.181f, 11.886f, 18.937f, 11.751f);
                p.lineTo(18.937f, 11.751f);
                p.close();
                p.moveTo(20.948f, 8.728f);
                p.lineTo(20.806f, 8.643f);
                p.lineTo(16.032f, 5.861f);
                p.cubicTo(15.79f, 5.719f, 15.489f, 5.719f, 15.247f, 5.861f);
                p.lineTo(9.409f, 9.23f);
                p.lineTo(9.409f, 6.897f);
                p.cubicTo(9.406f, 6.873f, 9.417f, 6.85f, 9.437f, 6.836f);
                p.lineTo(14.268f, 4.049f);
                p.cubicTo(15.779f, 3.179f, 17.657f, 3.26f, 19.088f, 4.258f);
                p.cubicTo(20.518f, 5.256f, 21.243f, 6.99f, 20.948f, 8.709f);
                p.lineTo(20.948f, 8.728f);
                p.close();
                p.moveTo(8.306f, 12.863f);
                p.lineTo(6.287f, 11.699f);
                p.cubicTo(6.266f, 11.687f, 6.252f, 11.666f, 6.248f, 11.643f);
                p.lineTo(6.248f, 6.074f);
                p.cubicTo(6.251f, 4.33f, 7.26f, 2.745f, 8.84f, 2.005f);
                p.cubicTo(10.419f, 1.266f, 12.283f, 1.506f, 13.624f, 2.621f);
                p.lineTo(13.482f, 2.701f);
                p.lineTo(8.704f, 5.459f);
                p.cubicTo(8.462f, 5.601f, 8.313f, 5.86f, 8.311f, 6.14f);
                p.lineTo(8.306f, 12.863f);
                p.close();
                p.moveTo(9.404f, 10.498f);
                p.lineTo(12.006f, 8.998f);
                p.lineTo(14.613f, 10.498f);
                p.lineTo(14.613f, 13.497f);
                p.lineTo(12.016f, 14.997f);
                p.lineTo(9.409f, 13.497f);
                p.lineTo(9.404f, 10.498f);
                p.close();
                break;
            case "site-linkedin":
                p.moveTo(20.447f, 20.452f);
                p.lineTo(16.893f, 20.452f);
                p.lineTo(16.893f, 14.883f);
                p.cubicTo(16.893f, 13.555f, 16.866f, 11.846f, 15.041f, 11.846f);
                p.cubicTo(13.188f, 11.846f, 12.905f, 13.291f, 12.905f, 14.785f);
                p.lineTo(12.905f, 20.452f);
                p.lineTo(9.351f, 20.452f);
                p.lineTo(9.351f, 9);
                p.lineTo(12.765f, 9);
                p.lineTo(12.765f, 10.561f);
                p.lineTo(12.811f, 10.561f);
                p.cubicTo(13.288f, 9.661f, 14.448f, 8.711f, 16.181f, 8.711f);
                p.cubicTo(19.782f, 8.711f, 20.448f, 11.081f, 20.448f, 14.166f);
                p.lineTo(20.448f, 20.452f);
                p.lineTo(20.447f, 20.452f);
                p.close();
                p.moveTo(5.337f, 7.433f);
                p.cubicTo(4.193f, 7.433f, 3.274f, 6.507f, 3.274f, 5.368f);
                p.cubicTo(3.274f, 4.23f, 4.194f, 3.305f, 5.337f, 3.305f);
                p.cubicTo(6.477f, 3.305f, 7.401f, 4.23f, 7.401f, 5.368f);
                p.cubicTo(7.401f, 6.507f, 6.476f, 7.433f, 5.337f, 7.433f);
                p.close();
                p.moveTo(7.119f, 20.452f);
                p.lineTo(3.555f, 20.452f);
                p.lineTo(3.555f, 9);
                p.lineTo(7.119f, 9);
                p.lineTo(7.119f, 20.452f);
                p.close();
                p.moveTo(22.225f, 0);
                p.lineTo(1.771f, 0);
                p.cubicTo(0.792f, 0, 0, 0.774f, 0, 1.729f);
                p.lineTo(0, 22.271f);
                p.cubicTo(0, 23.227f, 0.792f, 24, 1.771f, 24);
                p.lineTo(22.222f, 24);
                p.cubicTo(23.2f, 24, 24, 23.227f, 24, 22.271f);
                p.lineTo(24, 1.729f);
                p.cubicTo(24, 0.774f, 23.2f, 0, 22.222f, 0);
                p.lineTo(22.225f, 0);
                p.close();
                break;
        }
        return p;
    }
}
