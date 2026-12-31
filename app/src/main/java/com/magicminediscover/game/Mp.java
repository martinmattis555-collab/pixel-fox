package com.magicminediscover.game;

import java.nio.ByteBuffer;

/**
 * Partie a plusieurs. L'hote fait vivre les monstres et les envoie aux autres ; chaque joueur fait vivre son propre mage
 * (sorts, niveaux, butin) et signale a l'hote les degats qu'il inflige.
 */
final class Mp {
    static final float[] DIFF_HP = {0.7f, 1f, 1.45f}, DIFF_DMG = {0.7f, 1f, 1.35f}, DIFF_N = {0.8f, 1f, 1.25f};
    private static final int SNAP = 1, STATE = 2;

    /** Un autre joueur de la partie. */
    static final class Mate {
        boolean on, alive = true, flip, moving, admin;
        int cls, level = 1;
        float x, y, nx, ny, hp = 1, anim;
        String name = "";
        // ses sorts, pour les montrer aux autres : projectiles et zones recus, age du dernier envoi, bloc brut a relayer (hote)
        final java.util.ArrayList<Game.Shot> shots = new java.util.ArrayList<Game.Shot>();
        final java.util.ArrayList<Game.Zone> zones = new java.util.ArrayList<Game.Zone>();
        // ce qui tourne autour de lui : niveau des rochers et leur eveil, etoiles et leur eveil, bouclier, tempete, zone
        int rockLv, rockEvo, star, starEvo;
        boolean shield, blizzard, extraRock, ice;
        float area = 1f;
        float fxAge = 9f;
        byte[] fx;
        boolean fxFresh;
    }

    final Lobby lb;
    final int me, diff;
    final boolean host;
    final Mate[] mates = new Mate[Lobby.MAX];
    final Game.Enemy[] byId = new Game.Enemy[65536];
    private final ByteBuffer out = ByteBuffer.allocate(60000), ev = ByteBuffer.allocate(6000);
    private int nEv, seq, nextId = 1;
    private float sendT;
    /** Invite : vrai des que l'hote a envoye un premier etat du monde. */
    boolean got;
    int snaps, hitsIn, fxSeen;
    /** Faux : les sorts des equipiers ne sont pas affiches. */
    boolean showFx = true, showAura = true;
    private final ByteBuffer fxb = ByteBuffer.allocate(1500);
    private int addS, addZ;
    float dmgIn;

    Mp(Lobby lobby) {
        lb = lobby;
        me = lobby.slot;
        host = lobby.isHost();
        diff = lobby.diff;
        for (int i = 0; i < mates.length; i++) mates[i] = new Mate();
        roster();
    }

    /** Met a jour la liste des joueurs presents d'apres le salon. */
    private void roster() {
        for (int i = 0; i < mates.length; i++) {
            Mate m = mates[i];
            boolean on = i != me && lb.inRoom() && lb.names[i].length() > 0;
            if (on && !m.on) {
                m.alive = true;
                m.hp = 1;
            }
            m.on = on;
            if (on) m.name = lb.names[i];
        }
    }

    int count() {
        int n = 1;
        for (Mate m : mates) if (m.on) n++;
        return n;
    }

    boolean anyAlive() {
        for (Mate m : mates) if (m.on && m.alive) return true;
        return false;
    }

    Mate firstAlive() {
        for (Mate m : mates) if (m.on && m.alive) return m;
        return null;
    }

    /** Joueur vivant pris au hasard parmi les autres, ou null (alors : soi-meme). */
    Mate randomAlive(java.util.Random rnd, boolean selfDown) {
        int n = selfDown ? 0 : 1;
        for (Mate m : mates) if (m.on && m.alive) n++;
        if (n == 0) return null;
        int k = rnd.nextInt(n);
        if (!selfDown && k == 0) return null;
        if (!selfDown) k--;
        for (Mate m : mates) if (m.on && m.alive && k-- == 0) return m;
        return null;
    }

    /** Cible d'un monstre : l'autre joueur vivant le plus proche, ou null si c'est le joueur local. */
    Mate target(float x, float y, float px, float py, boolean selfDown) {
        float best = selfDown ? Float.MAX_VALUE : (px - x) * (px - x) + (py - y) * (py - y);
        Mate out = null;
        for (Mate m : mates) {
            if (!m.on || !m.alive) continue;
            float d = (m.x - x) * (m.x - x) + (m.y - y) * (m.y - y);
            if (d < best) {
                best = d;
                out = m;
            }
        }
        return out;
    }

    int newId(Game.Enemy e) {
        for (int k = 0; k < 65535; k++) {
            int id = nextId;
            nextId = nextId >= 65535 ? 1 : nextId + 1;
            if (byId[id] == null) {
                byId[id] = e;
                return id;
            }
        }
        return 0;
    }

    void evShot(Game.EShot s) {
        if (ev.remaining() < 32 || nEv >= 250) return;
        ev.put((byte) 1).putFloat(s.x).putFloat(s.y).putFloat(s.vx).putFloat(s.vy).putFloat(s.dmg).put((byte) s.elem);
        nEv++;
    }

    void evHazard(Game.Hazard h) {
        if (ev.remaining() < 32 || nEv >= 250) return;
        ev.put((byte) 2).putFloat(h.x).putFloat(h.y).putFloat(h.r).putFloat(h.delay).putFloat(h.dmg).put((byte) h.elem);
        nEv++;
    }

    private static int flags(boolean alive, boolean flip, boolean moving) {
        return (alive ? 1 : 0) | (flip ? 2 : 0) | (moving ? 4 : 0);
    }

    private static short clamp(float v) {
        return (short) Math.max(-32000, Math.min(32000, Math.round(v)));
    }

    /** Sorts du joueur local a montrer aux autres : projectiles, zones et nouveaux lasers, places par rapport a lui. */
    private int buildFx(Game g) {
        fxb.clear();
        fxb.putFloat(g.px).putFloat(g.py);
        int n = Math.min(48, g.shots.size());
        fxb.put((byte) n);
        for (int i = 0; i < n; i++) {
            Game.Shot s = g.shots.get(i);
            fxb.putShort(clamp(s.x - g.px)).putShort(clamp(s.y - g.py)).putShort(clamp(s.vx)).putShort(clamp(s.vy)).put((byte) (s.kind | (s.look << 4))).put((byte) s.elem).put((byte) Math.min(255, (int) s.r));
        }
        n = Math.min(16, g.zones.size());
        fxb.put((byte) n);
        for (int i = 0; i < n; i++) {
            Game.Zone z = g.zones.get(i);
            fxb.putShort(clamp(z.x - g.px)).putShort(clamp(z.y - g.py)).putShort((short) Math.min(30000, (int) z.r)).put((byte) (z.kind | (z.look << 4))).put((byte) z.elem)
                    .put((byte) Math.max(0, Math.min(255, (int) (z.life * 10)))).put((byte) Math.max(0, Math.min(255, (int) (z.t * 10))));
        }
        int at = fxb.position(), nl = 0;
        fxb.put((byte) 0);
        for (int i = 0; i < g.lasers.size() && nl < 12; i++) {
            float[] l = g.lasers.get(i);
            if (l.length < 8 || l[7] != 0) continue;
            l[7] = 1;
            fxb.putShort(clamp(l[0] - g.px)).putShort(clamp(l[1] - g.py)).putShort(clamp(l[2] - g.px)).putShort(clamp(l[3] - g.py))
                    .put((byte) Math.max(1, Math.min(255, (int) (l[5] * 4)))).put((byte) Math.max(0, Math.min(255, (int) (l[6] * 50))));
            nl++;
        }
        fxb.put(at, (byte) nl);
        // effets autour du mage
        fxb.put((byte) g.rockLv()).put((byte) g.rockEvo).put((byte) g.star).put((byte) g.starEvo)
                .put((byte) ((g.sp[Data.S_SHIELD] > 0 && g.shieldUp ? 1 : 0) | (g.sp[Data.F_BLIZZARD] > 0 ? 2 : 0) | (g.projBonus > 0 ? 4 : 0) | (g.sp[Data.F_AVALANCHE] > 0 ? 8 : 0)))
                .put((byte) Math.max(0, Math.min(255, (int) (g.areaMul * 40))));
        return fxb.position();
    }

    /** Lit les sorts d'un equipier. */
    private void readFx(Game g, Mate m, ByteBuffer in) {
        float ox = in.getFloat(), oy = in.getFloat();
        if (Float.isNaN(ox) || Float.isNaN(oy)) return;
        m.shots.clear();
        m.zones.clear();
        int n = in.get() & 255;
        for (int i = 0; i < n; i++) {
            Game.Shot s = new Game.Shot();
            s.x = ox + in.getShort();
            s.y = oy + in.getShort();
            s.vx = in.getShort();
            s.vy = in.getShort();
            int sk = in.get() & 255;
            s.kind = Math.min(9, sk & 15);
            s.look = (sk >> 4) & 3;
            s.elem = Math.min(7, in.get() & 255);
            s.r = in.get() & 255;
            s.life = 1f;
            if (i < 48) m.shots.add(s);
        }
        n = in.get() & 255;
        for (int i = 0; i < n; i++) {
            Game.Zone z = new Game.Zone();
            z.x = ox + in.getShort();
            z.y = oy + in.getShort();
            z.r = in.getShort() & 0xFFFF;
            int zk = in.get() & 255;
            z.kind = Math.min(10, zk & 15);
            z.look = (zk >> 4) & 3;
            z.elem = Math.min(7, in.get() & 255);
            z.life = (in.get() & 255) / 10f;
            z.t = (in.get() & 255) / 10f;
            z.max = z.life + z.t;
            if (i < 16) m.zones.add(z);
        }
        n = in.get() & 255;
        for (int i = 0; i < n; i++) {
            float x1 = ox + in.getShort(), y1 = oy + in.getShort(), x2 = ox + in.getShort(), y2 = oy + in.getShort();
            float w = (in.get() & 255) / 4f, life = (in.get() & 255) / 50f;
            if (!showFx || g.lasers.size() >= 40) continue;
            boolean steady = life < 0.05f;
            g.lasers.add(new float[]{x1, y1, x2, y2, steady ? 0.13f : life, w, steady ? 0.03f : life, 1});
        }
        if (in.remaining() >= 6) {
            m.rockLv = Math.min(Data.SPELL_MAX, in.get() & 255);
            m.rockEvo = Math.min(3, in.get() & 255);
            m.star = Math.min(Data.STAR_MAX, in.get() & 255);
            m.starEvo = Math.min(3, in.get() & 255);
            int f = in.get() & 255;
            m.shield = (f & 1) != 0;
            m.blizzard = (f & 2) != 0;
            m.extraRock = (f & 4) != 0;
            m.ice = (f & 8) != 0;
            m.area = Math.max(0.5f, Math.min(4f, (in.get() & 255) / 40f));
        }
        m.fxAge = 0;
        fxSeen = Math.max(fxSeen, m.shots.size() + m.zones.size());
    }

    /** Ajoute les sorts des equipiers aux listes du jeu le temps de les dessiner. */
    void ghostsIn(Game g) {
        addS = addZ = 0;
        if (!showFx) return;
        for (Mate m : mates) {
            if (!m.on) continue;
            g.shots.addAll(m.shots);
            g.zones.addAll(m.zones);
            addS += m.shots.size();
            addZ += m.zones.size();
        }
    }

    void ghostsOut(Game g) {
        for (int i = 0; i < addS; i++) g.shots.remove(g.shots.size() - 1);
        for (int i = 0; i < addZ; i++) g.zones.remove(g.zones.size() - 1);
        addS = addZ = 0;
    }

    /** Lit les messages recus et les applique au jeu. */
    void receive(Game g) {
        roster();
        for (int i = 0; i < lb.bins.size(); i++) {
            byte[] b = lb.bins.get(i);
            try {
                ByteBuffer in = ByteBuffer.wrap(b);
                if (host) {
                    int slot = in.get() & 255;
                    if (slot < mates.length && slot != me && (in.get() & 255) == STATE) hostRead(g, mates[slot], in);
                } else if ((in.get() & 255) == SNAP) {
                    guestRead(g, in);
                }
            } catch (RuntimeException bad) {
                // message abime ou trop court : on l'ignore
            }
        }
        lb.bins.clear();
    }

    private void readPlayer(Mate m, ByteBuffer in, boolean snap) {
        int f = in.get() & 255;
        m.alive = (f & 1) != 0;
        m.flip = (f & 2) != 0;
        m.moving = (f & 4) != 0;
        m.admin = (f & 8) != 0;
        m.cls = Math.max(0, Math.min(Data.N_CLASS - 1, in.get() & 255));
        m.hp = (in.get() & 255) / 255f;
        m.level = in.get() & 255;
        float x = in.getFloat(), y = in.getFloat();
        if (Float.isNaN(x) || Float.isNaN(y)) return;
        if (m.nx == 0 && m.ny == 0 && m.x == 0 && m.y == 0) {
            m.x = x;
            m.y = y;
        }
        m.nx = x;
        m.ny = y;
    }

    private void hostRead(Game g, Mate m, ByteBuffer in) {
        readPlayer(m, in, false);
        int n = in.getShort() & 0xFFFF;
        for (int i = 0; i < n; i++) {
            int id = in.getShort() & 0xFFFF;
            float dmg = in.getFloat();
            int st = in.get() & 255, slow = in.get() & 255;
            Game.Enemy e = byId[id];
            if (e == null || e.id != id || e.hp <= 0 || !(dmg >= 0)) continue;
            e.hp -= Math.min(dmg, 1e7f);
            hitsIn++;
            dmgIn += dmg;
            if (dmg > 0) e.flash = 0.1f;
            if (st > 0 && !e.boss) e.stun = Math.max(e.stun, Math.min(6f, st / 10f));
            if (slow > 0) e.slow = Math.max(e.slow, Math.min(6f, slow / 10f));
        }
        if (in.remaining() >= 2) {
            int len = in.getShort() & 0xFFFF;
            if (len >= 11 && len <= 1500 && len <= in.remaining()) {
                byte[] raw = new byte[len];
                in.get(raw);
                m.fx = raw;
                m.fxFresh = true;
                readFx(g, m, ByteBuffer.wrap(raw));
            }
        }
    }

    private void guestRead(Game g, ByteBuffer in) {
        seq++;
        snaps++;
        got = true;
        g.time = in.getFloat();
        int np = in.get() & 255;
        for (int i = 0; i < np; i++) {
            int slot = in.get() & 255;
            if (slot == me || slot >= mates.length) in.position(in.position() + 12);
            else readPlayer(mates[slot], in, true);
        }
        float cx = in.getFloat(), cy = in.getFloat(), bossMax = in.getFloat();
        int n = in.getShort() & 0xFFFF;
        for (int i = 0; i < n; i++) {
            int id = in.getShort() & 0xFFFF, type = in.get() & 255, f = in.get() & 255;
            float x = cx + in.getShort(), y = cy + in.getShort(), hp = in.getFloat();
            if (id == 0 || type >= Data.EN.length) continue;
            Game.Enemy e = byId[id];
            if (e == null || e.type != type) {
                if (e != null) e.seen = -1;
                e = g.spawn(type, x, y, (f & 1) != 0);
                e.id = id;
                byId[id] = e;
                e.hp = e.last = hp;
                e.maxHp = e.boss && bossMax > 0 ? bossMax : hp;
                if (e.boss) g.boss = e;
            } else {
                float unsent = Math.max(0f, e.last - e.hp);
                float v = Math.min(e.hp, hp - unsent);
                if (e.dead && hp > 0 && (e.deadT += 0.12f) > 1.5f) {
                    // l'hote le voit toujours debout : on le remet en jeu
                    e.dead = false;
                    e.deadT = 0;
                    v = hp;
                    unsent = 0;
                }
                if (!e.dead) {
                    e.hp = v;
                    e.last = v + unsent;
                }
            }
            e.nx = x;
            e.ny = y;
            e.flip = (f & 2) != 0;
            e.hostFz = (f & 4) != 0;
            e.state = (f & 8) != 0 ? 1 : 0;
            e.seen = seq;
        }
        // monstres absents de l'etat recu : ils sont morts chez l'hote
        for (int i = g.enemies.size() - 1; i >= 0; i--) {
            Game.Enemy e = g.enemies.get(i);
            if (e.seen == seq) continue;
            if (!e.dead && e.seen >= 0) g.netKill(e);
            if (byId[e.id] == e) byId[e.id] = null;
            g.removeEnemy(i);
        }
        int ne = in.get() & 255;
        for (int i = 0; i < ne; i++) {
            int k = in.get();
            float a = in.getFloat(), b = in.getFloat(), c = in.getFloat(), d = in.getFloat(), dmg = in.getFloat();
            int elem = Math.max(0, Math.min(7, in.get() & 255));
            if (k == 1) g.netShot(a, b, c, d, dmg, elem);
            else if (k == 2) g.netHazard(a, b, c, d, dmg, elem);
        }
        int nb = in.remaining() > 0 ? in.get() & 255 : 0;
        for (int i = 0; i < nb; i++) {
            int slot = in.get() & 255, len = in.getShort() & 0xFFFF, pos = in.position();
            if (slot != me && slot < mates.length && len >= 11) readFx(g, mates[slot], in);
            in.position(pos + len);
        }
    }

    /** Envoie l'etat du monde (hote) ou celui de son mage et ses degats (invite), plusieurs fois par seconde. */
    void send(Game g, float dt) {
        for (Mate m : mates) {
            if (!m.on) continue;
            float k = Math.min(1f, dt * 10f);
            m.x += (m.nx - m.x) * k;
            m.y += (m.ny - m.y) * k;
            if (m.moving) m.anim += dt;
            m.fxAge += dt;
            if (m.fxAge > 0.6f) {
                m.shots.clear();
                m.zones.clear();
                m.rockLv = m.star = 0;
                m.shield = m.blizzard = false;
            }
            for (int i = 0; i < m.shots.size(); i++) {
                Game.Shot q = m.shots.get(i);
                q.x += q.vx * dt;
                q.y += q.vy * dt;
            }
            for (int i = 0; i < m.zones.size(); i++) {
                Game.Zone z = m.zones.get(i);
                z.t += dt;
                z.life = Math.max(0.01f, z.life - dt);
            }
        }
        sendT -= dt;
        if (sendT > 0 || lb.net.state != Net.OPEN) return;
        sendT = host ? 0.12f : 0.08f;
        out.clear();
        int hp = (int) (255 * Math.max(0f, Math.min(1f, g.hp / Math.max(1f, g.maxHp))));
        int fl = flags(!g.down && g.state != Game.DEAD, g.flip, g.moving) | (g.admin ? 8 : 0);
        if (!host) {
            out.put((byte) STATE).put((byte) fl).put((byte) g.cls).put((byte) hp).put((byte) Math.min(255, g.level)).putFloat(g.px).putFloat(g.py);
            int at = out.position(), n = 0;
            out.putShort((short) 0);
            for (int i = 0; i < g.enemies.size() && out.remaining() > 16; i++) {
                Game.Enemy e = g.enemies.get(i);
                float d = e.last - e.hp;
                float st = Math.max(e.freeze, e.stun);
                if (d < 0.01f && st < 0.2f && e.slow < 0.2f) continue;
                e.last = e.hp;
                out.putShort((short) e.id).putFloat(Math.max(0f, d)).put((byte) Math.max(0, Math.min(60, (int) (st * 10)))).put((byte) Math.max(0, Math.min(60, (int) (e.slow * 10))));
                n++;
            }
            out.putShort(at, (short) n);
            int fl2 = buildFx(g);
            out.putShort((short) fl2).put(fxb.array(), 0, fl2);
            lb.net.sendBin(out.array(), out.position());
            return;
        }
        out.put((byte) SNAP).putFloat(g.time).put((byte) count());
        out.put((byte) me).put((byte) fl).put((byte) g.cls).put((byte) hp).put((byte) Math.min(255, g.level)).putFloat(g.px).putFloat(g.py);
        for (int i = 0; i < mates.length; i++) {
            Mate m = mates[i];
            if (!m.on) continue;
            out.put((byte) i).put((byte) (flags(m.alive, m.flip, m.moving) | (m.admin ? 8 : 0))).put((byte) m.cls).put((byte) (m.hp * 255)).put((byte) m.level).putFloat(m.nx).putFloat(m.ny);
        }
        out.putFloat(g.px).putFloat(g.py).putFloat(g.boss != null ? g.boss.maxHp : 0f);
        int room = (out.remaining() - ev.position() - 8 - 6200) / 12;
        int n = Math.min(g.enemies.size(), room);
        out.putShort((short) n);
        for (int i = 0; i < n; i++) {
            Game.Enemy e = g.enemies.get(i);
            int f = (e.elite ? 1 : 0) | (e.flip ? 2 : 0) | (e.freeze > 0 || e.stun > 0 ? 4 : 0) | (e.state == 1 ? 8 : 0);
            out.putShort((short) e.id).put((byte) e.type).put((byte) f).putShort(clamp(e.x - g.px)).putShort(clamp(e.y - g.py)).putFloat(Math.max(0.01f, e.hp));
        }
        out.put((byte) nEv);
        ev.flip();
        out.put(ev);
        ev.clear();
        nEv = 0;
        // sorts de chaque joueur, pour que les autres les voient
        int at = out.position(), nb = 1;
        out.put((byte) 0);
        int len = buildFx(g);
        out.put((byte) me).putShort((short) len).put(fxb.array(), 0, len);
        for (int i = 0; i < mates.length; i++) {
            Mate m = mates[i];
            if (!m.on || !m.fxFresh || m.fx == null || out.remaining() < m.fx.length + 8) continue;
            m.fxFresh = false;
            out.put((byte) i).putShort((short) m.fx.length).put(m.fx);
            nb++;
        }
        out.put(at, (byte) nb);
        lb.net.sendBin(out.array(), out.position());
    }
}
