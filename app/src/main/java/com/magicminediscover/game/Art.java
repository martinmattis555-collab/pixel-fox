package com.magicminediscover.game;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

/** Sprites en pixel art et police 3x5. */
final class Art {
    private Art() {}

    static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789+-:./%!?<>*',";
    static final String[] FONT = {
            "010101111101101", "110101110101110", "011100100100011", "110101101101110",
            "111100110100111", "111100110100100", "011100101101011", "101101111101101",
            "111010010010111", "001001001101010", "101101110101101", "100100100100111",
            "101111111101101", "110101101101101", "010101101101010", "110101110100100",
            "010101101110011", "110101110101101", "011100010001110", "111010010010010",
            "101101101101111", "101101101101010", "101101111111101", "101101010101101",
            "101101010010010", "111001010100111",
            "111101101101111", "010110010010111", "110001010100111", "110001010001110",
            "101101111001001", "111100110001110", "011100111101111", "111001010010010",
            "111101111101111", "111101111001110",
            "000010111010000", "000000111000000", "000010000010000", "000000000000010",
            "001001010100100", "101001010100101", "010010010000010", "110001010000010",
            "001010100010001", "100010001010100", "000101010101000", "010010000000000",
            "000000000010100"};

    static final String[] WIZARD = {
            "......RR........",
            ".....RRRR.......",
            ".....RRRr.......",
            "....RRRRr.......",
            "....RRRRRr....y.",
            "...RRRRRRr...yYy",
            "..RRRRRRRRRr..y.",
            ".rrrrrrrrrrrr.b.",
            "...ffkffkf....b.",
            "...fffffff....b.",
            "...wwwwwww...fb.",
            "..RwwwwwwwRRRfb.",
            "..RRwwwwwRRr..b.",
            "..RRRwwwRRRr..b.",
            "..RRRRRRRRRr..b.",
            "..kk.....kk...b."};
    static final String[] SLIME = {
            "........",
            "..gggg..",
            ".gggggg.",
            ".gkggkg.",
            "gggggggg",
            "gggggggg",
            "gGggggGg",
            ".GGGGGG."};
    static final String[] BAT = {
            "p......p",
            "pp.pp.pp",
            "pppppppp",
            ".pwppwp.",
            "..pppp..",
            "...pp...",
            "........",
            "........"};
    static final String[] SKELETON = {
            "..wwww..",
            ".wwwwww.",
            ".wkwwkw.",
            ".wwwwww.",
            "..wkkw..",
            ".wwwwww.",
            "..w..w..",
            ".ww..ww."};
    static final String[] GOLEM = {
            "...ssssss...",
            "..ssssssss..",
            "..shsssshs..",
            "..ssssssss..",
            ".sssskksss..",
            "ssssssssssss",
            "ss.ssssss.ss",
            "ss.ssssss.ss",
            "ss.ssssss.ss",
            "...ss..ss...",
            "...ss..ss...",
            "..sss..sss.."};
    static final String[] BOSS = {
            "d..............d",
            "dd............dd",
            ".dd..dddddd..dd.",
            "..dddddddddddd..",
            "..dddddddddddd..",
            ".ddyydddddyyddd.",
            ".ddykddddddkydd.",
            ".dddddddddddddd.",
            ".ddddkkkkkkdddd.",
            ".dddkwkwwkwkddd.",
            "..dddkkkkkkddd..",
            "..dddddddddddd..",
            "...dddddddddd...",
            "...ddd....ddd...",
            "...ddd....ddd...",
            "..dddd....dddd.."};
    static final String[] COIN = {
            "..yyyy..",
            ".yYYYYy.",
            "yYYbbYYy",
            "yYbYYYYy",
            "yYbYYYYy",
            "yYYbbYYy",
            ".yYYYYy.",
            "..yyyy.."};
    static final String[] GEM = {
            "..cccc..",
            ".cCCCCc.",
            "cCCwCCCc",
            "cCCCCCCc",
            ".cCCCCc.",
            "..cCCc..",
            "...cc...",
            "........"};
    static final String[] HEART = {
            ".hh..hh.",
            "hhhhhhhh",
            "hwhhhhhh",
            "hhhhhhhh",
            ".hhhhhh.",
            "..hhhh..",
            "...hh...",
            "........"};
    static final String[] GEAR = {
            "...ss...",
            ".s.ss.s.",
            "..ssss..",
            "sss..sss",
            "sss..sss",
            "..ssss..",
            ".s.ss.s.",
            "...ss..."};
    static final String[] STAR = {
            "...yy...",
            "...yy...",
            "yyyyyyyy",
            ".yyyyyy.",
            "..yyyy..",
            ".yyyyyy.",
            ".yy..yy.",
            "yy....yy"};
    static final String[] BAG = {
            "..bbbb..",
            ".b....b.",
            "oooooooo",
            "oooooooo",
            "ooyyyyoo",
            "oooyyooo",
            "oooooooo",
            ".oooooo."};
    static final String[] DNA = {
            "g......c",
            ".g....c.",
            "..gwwc..",
            "...cg...",
            "..cwwg..",
            ".c....g.",
            "c......g",
            ".c....g."};
    static final String[] PERSON = {
            "...pp...",
            "..pppp..",
            ".pppppp.",
            "..ffff..",
            "..wwww..",
            ".ppwwpp.",
            ".pppppp.",
            ".pp..pp."};
    static final String[] BOOK = {
            ".bbbbbb.",
            "bwwwwwwb",
            "bwkkkkwb",
            "bwwwwwwb",
            "bwkkkkwb",
            "bwwwwwwb",
            "bbbbbbbb",
            ".bbbbbb."};
    static final String[] POTION = {
            "...ww...",
            "...bb...",
            "..w..w..",
            ".w....w.",
            ".whhhhw.",
            ".whhhhw.",
            ".whhhhw.",
            "..wwww.."};

    static int color(char ch, int robe, int robeDark) {
        switch (ch) {
            case 'R': return robe;
            case 'r': return robeDark;
            case 'f': return 0xFFF2C79A;
            case 'k': return 0xFF20202A;
            case 'w': return 0xFFFFFFFF;
            case 'y': return 0xFFFFC62E;
            case 'Y': return 0xFFFFEE9A;
            case 'b': return 0xFF8A5A2B;
            case 'g': return 0xFF4CC04C;
            case 'G': return 0xFF2A7A2A;
            case 'p': return 0xFF9A5BD0;
            case 's': return 0xFF8A8FA0;
            case 'd': return 0xFFC0392B;
            case 'c': return 0xFF2AA8E0;
            case 'C': return 0xFF7FE0FF;
            case 'h': return 0xFFFF5A5A;
            case 'o': return 0xFFF08A24;
            default: return 0;
        }
    }

    static Bitmap make(String[] rows, int robe, int robeDark) {
        int h = rows.length, w = rows[0].length();
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint();
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < rows[j].length(); i++) {
                int col = color(rows[j].charAt(i), robe, robeDark);
                if (col != 0) {
                    p.setColor(col);
                    c.drawRect(i, j, i + 1, j + 1, p);
                }
            }
        }
        return b;
    }

    static Bitmap make(String[] rows) {
        return make(rows, 0xFF6A3FD0, 0xFF45288F);
    }
}
