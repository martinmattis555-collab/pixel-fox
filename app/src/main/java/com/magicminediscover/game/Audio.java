package com.magicminediscover.game;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;

/** Effets sonores (SoundPool) et musique en boucle (MediaPlayer). Ne plante jamais : le son est facultatif. */
final class Audio {
    static final int ARCANE = 0, FIRE = 1, BOOM = 2, ICE = 3, ZAP = 4, WATER = 5, QUAKE = 6, SHADOW = 7, LIGHT = 8, HIT = 9, DIE = 10, XP = 11,
            COIN = 12, LEVELUP = 13, HURT = 14, BOSS = 15, THUNDER = 16, CHEST = 17, LEGEND = 18, CLICK = 19, BUY = 20, ERROR = 21,
            GAMEOVER = 22, SHIELD = 23, HEAL = 24;
    private static final String[] NAMES = {"arcane", "fire", "boom", "ice", "zap", "water", "quake", "shadow", "light", "hit", "die", "xp",
            "coin", "levelup", "hurt", "boss", "thunder", "chest", "legend", "click", "buy", "error", "gameover", "shield", "heal"};
    /** Son de lancement par element. */
    static final int[] ELEM_SFX = {FIRE, ICE, ZAP, WATER, QUAKE, SHADOW, LIGHT, ARCANE};

    private final AssetManager am;
    private SoundPool pool;
    private final int[] ids = new int[NAMES.length];
    private final long[] last = new long[NAMES.length];
    private MediaPlayer mp;
    private int current = -1, wanted = -1;
    /** Volumes de 0 a 1 ; 0 coupe le son ou la musique. */
    float soundVol = 1f, musicVol = 1f;
    private boolean paused;

    Audio(AssetManager am) {
        this.am = am;
        try {
            AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
            pool = new SoundPool.Builder().setMaxStreams(10).setAudioAttributes(aa).build();
            for (int i = 0; i < NAMES.length; i++) {
                AssetFileDescriptor fd = am.openFd("snd/" + NAMES[i] + ".ogg");
                ids[i] = pool.load(fd, 1);
                fd.close();
            }
        } catch (Exception e) {
            pool = null;
        }
    }

    void play(int id, float vol) {
        if (soundVol <= 0 || pool == null || paused) return;
        vol *= soundVol;
        long now = System.currentTimeMillis();
        long gap = id == HIT || id == DIE || id == XP ? 55 : 90;
        if (now - last[id] < gap) return;
        last[id] = now;
        try {
            pool.play(ids[id], vol, vol, 1, 0, 1f);
        } catch (Exception ignored) {
            // son facultatif
        }
    }

    void play(int id) {
        play(id, 0.8f);
    }

    /** 0 = menu, 1 = combat, -1 = silence. */
    void music(int which) {
        wanted = which;
        if (musicVol <= 0 || paused) which = -1;
        if (which == current) {
            // meme morceau : on ajuste seulement le volume
            try {
                if (mp != null) mp.setVolume(0.55f * musicVol, 0.55f * musicVol);
            } catch (Exception ignored) {
                // lecteur indisponible
            }
            return;
        }
        try {
            if (mp != null) {
                mp.release();
                mp = null;
            }
            current = which;
            if (which < 0) return;
            AssetFileDescriptor fd = am.openFd(which == 0 ? "snd/menu.ogg" : "snd/battle.ogg");
            mp = new MediaPlayer();
            mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            fd.close();
            mp.setLooping(true);
            mp.setVolume(0.55f * musicVol, 0.55f * musicVol);
            mp.prepare();
            mp.start();
        } catch (Exception e) {
            mp = null;
            current = -1;
        }
    }

    void refresh() {
        music(wanted);
    }

    void pause() {
        paused = true;
        music(wanted);
        try {
            if (pool != null) pool.autoPause();
        } catch (Exception ignored) {
            // son facultatif
        }
    }

    void resume() {
        paused = false;
        music(wanted);
        try {
            if (pool != null) pool.autoResume();
        } catch (Exception ignored) {
            // son facultatif
        }
    }

    void release() {
        try {
            if (mp != null) mp.release();
            if (pool != null) pool.release();
        } catch (Exception ignored) {
            // son facultatif
        }
        mp = null;
        pool = null;
    }
}
