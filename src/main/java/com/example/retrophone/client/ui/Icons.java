package com.example.retrophone.client.ui;

/** Original 12x12 pixel icons, one character per pixel. */
public final class Icons {
    public static final String[][] ALL = {
        { // call: handset
            "............", ".KKK........", "KGGGK.......", "KGGGK.......", "KGGK........", ".KGK........",
            ".KGGK...KK..", "..KGGK.KGGK.", "...KGGKGGGGK", "....KGGGGGGK", ".....KKGGGK.", ".......KKK.."},
        { // sms: envelope
            "............", "............", "KKKKKKKKKKKK", "KKWWWWWWWWKK", "KWKWWWWWWKWK", "KWWKWWWWKWWK",
            "KWWWKKKKWWWK", "KWWWWWWWWWWK", "KWWWWWWWWWWK", "KKKKKKKKKKKK", "............", "............"},
        { // camera
            "............", "...KKKK.....", "..KSSSSK....", "KKKKKKKKKKKK", "KSSSSSSSSRSK", "KSSSKKKKSSSK",
            "KSSKBBBBKSSK", "KSSKBWBBKSSK", "KSSKBBBBKSSK", "KSSSKKKKSSSK", "KKKKKKKKKKKK", "............"},
        { // photos: landscape
            "KKKKKKKKKKKK", "KBBBBBBBBBBK", "KBBBBBBBYYBK", "KBBBBBBBYYBK", "KBBBGBBBBBBK", "KBBGGGBBBBBK",
            "KBGGGGGBBGBK", "KGGGGGGGGGGK", "KGGGGGGGGGGK", "KGGGGGGGGGGK", "KKKKKKKKKKKK", "............"},
        { // snake
            "............", "..KKKKKKK...", ".KGGGGGGGK..", ".KGKKKKKGK..", ".KGK....KK..", ".KGGGGGGGK..",
            "..KKKKKKGGK.", ".KKK...KKGK.", "KGWGKKKKGGK.", "KGGGGGGGGGK.", ".KKKKKKKKK..", "..R........."},
        { // bird game
            "............", "....KKKKK...", "..KKYYYKWWK.", ".KYYYYKWWKWK", "KWWWKYKWWKWK", "KWWWWKYKWWK.",
            "KWWWKYYYKKKK", ".KKKYYYKRRRK", "KYYYYYKRKKK.", ".KYYYYYKRRK.", "..KKKKKKKKK.", "............"},
        { // friends
            "............", "..KK....KK..", ".KOOK..KBBK.", ".KOOK..KBBK.", "..KK....KK..", ".KKKK..KKKK.",
            "KRRRRKKGGGGK", "KRRRRKKGGGGK", "KRRRRKKGGGGK", "KKKKKKKKKKKK", "............", "............"},
        { // notes
            ".KKKKKKKKK..", ".KYYYYYYYKK.", ".KYYYYYYYYK.", ".KYKKKKKYYK.", ".KYYYYYYYYK.", ".KYKKKKKKYK.",
            ".KYYYYYYYYK.", ".KYKKKKYYYK.", ".KYYYYYYYYK.", ".KYYYYYYYYK.", ".KKKKKKKKKK.", "............"},
        { // calculator
            ".KKKKKKKKKK.", ".KSSSSSSSSK.", ".KSGGGGGGSK.", ".KSGGGGGGSK.", ".KSSSSSSSSK.", ".KSWKSWKSOK.",
            ".KSKKSKKSKK.", ".KSWKSWKSOK.", ".KSKKSKKSKK.", ".KSWKSWKSOK.", ".KSSSSSSSSK.", ".KKKKKKKKKK."},
        { // clock
            "....KKKK....", "..KKWWWWKK..", ".KWWWKWWWWK.", ".KWWWKWWWWK.", "KWWWWKWWWWWK", "KWWWWKWWWWWK",
            "KWWWWRRRRWWK", "KWWWWWWWWWWK", ".KWWWWWWWWK.", ".KWWWWWWWWK.", "..KKWWWWKK..", "....KKKK...."},
        { // alerts: bell
            ".....KK.....", "....KYYK....", "...KYYYYK...", "..KYWYYYYK..", "..KYWYYYYK..", "..KYYYYYYK..",
            ".KYYYYYYYYK.", ".KYYYYYYYYK.", "KKKKKKKKKKKK", "....KOOK....", ".....KK.....", "............"},
        { // setup: gear
            "....KKKK....", ".KK.KSSK.KK.", "KSSKSSSSKSSK", "KSSSSSSSSSSK", ".KSSSKKSSSK.", "KKSSK..KSSKK",
            "KSSSK..KSSSK", ".KSSSKKSSSK.", "KSSSSSSSSSSK", "KSSKSSSSKSSK", ".KK.KSSK.KK.", "....KKKK...."}};

    private static int color(char c) {
        return switch (c) {
            case 'K' -> 0xFF1B1B22;
            case 'W' -> 0xFFF7F7F2;
            case 'S' -> 0xFFA9B4C2;
            case 'R' -> 0xFFE0443E;
            case 'G' -> 0xFF3DBE5B;
            case 'B' -> 0xFF4C9BE8;
            case 'Y' -> 0xFFFFD23F;
            case 'O' -> 0xFFF28C28;
            default -> 0;
        };
    }

    public static void draw(Ui ui, int icon, int x, int y, int size) {
        String[] rows = ALL[icon];
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                int color = color(rows[row].charAt(col));
                if (color != 0) ui.fill(x + col * size, y + row * size, size, size, color);
            }
        }
    }

    private Icons() {}
}
