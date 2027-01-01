package com.example.retrophone.client.ui;

/** Round call buttons with small original pixel icons. */
public final class CallControls {
    public static final String[] MIC = {
            "...##...", "..####..", "..####..", "#.####.#", "#..##..#", ".######.", "...##...", "..####.."};
    public static final String[] SPEAKER = {
            "...#....", "..##..#.", "####...#", "####.#.#", "####.#.#", "####...#", "..##..#.", "...#...."};
    public static final String[] CAMERA = {
            "........", "..##....", "########", "###..###", "##....##", "###..###", "########", "........"};
    public static final String[] FLIP = {
            "..####..", ".#....#.", "#....###", "......#.", ".#......", "###....#", ".#....#.", "..####.."};
    public static final String[] CHAT = {
            ".######.", "########", "########", "########", "########", ".######.", ".##.....", "#......."};
    public static final String[] HANG_UP = {
            "........", "........", "..####..", "########", "##....##", "##....##", "........", "........"};
    public static final String[] ACCEPT = {
            "##......", "###.....", "###.....", ".##.....", ".###....", "..###.##", "...#####", ".....###"};

    /** A circle of diameter 20 centred on (cx, cy + 10) with a label underneath. */
    public static void round(Ui ui, String[] icon, String label, int cx, int cy, int color, Runnable action) {
        int radius = 10;
        for (int row = 0; row < radius * 2; row++) {
            double dy = row + 0.5 - radius;
            int half = (int) Math.round(Math.sqrt(radius * radius - dy * dy));
            ui.fill(cx - half, cy + row, half * 2, 1, color);
        }
        for (int row = 0; row < icon.length; row++) {
            for (int col = 0; col < icon[row].length(); col++) {
                if (icon[row].charAt(col) == '#') ui.fill(cx - 4 + col, cy + 6 + row, 1, 1, 0xFFFFFFFF);
            }
        }
        ui.context.drawText(ui.font, label, cx - ui.font.getWidth(label) / 2, cy + 22, 0xFFFFFFFF, true);
        ui.area(cx - radius, cy, radius * 2, 30, action);
    }

    private CallControls() {}
}
