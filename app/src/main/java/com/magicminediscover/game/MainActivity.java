package com.magicminediscover.game;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {

    /** Dossier de la derniere version publiee sur GitHub. */
    private static final String LATEST = "https://github.com/martinmattis555-collab/pixel-fox/releases/latest/download/";

    private GameView view;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        view = new GameView(this);
        setContentView(view);
        hideBars();
    }

    @Override
    protected void onResume() {
        super.onResume();
        view.onAppResume();
        checkUpdate();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideBars();
    }

    @Override
    protected void onPause() {
        super.onPause();
        view.onAppPause();
    }

    @Override
    protected void onDestroy() {
        view.onAppDestroy();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (!view.onBack()) super.onBackPressed();
    }

    int versionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    String versionLabel() {
        return "2." + versionCode();
    }

    /** Compare le numero de version installe avec celui publie sur GitHub. */
    private void checkUpdate() {
        final int current = versionCode();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(LATEST + "version.txt").openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(8000);
                    BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                    String line = r.readLine();
                    r.close();
                    if (line != null && Integer.parseInt(line.trim()) > current) view.updateAvailable = true;
                } catch (Exception ignored) {
                    // pas de reseau : on reessaiera au prochain lancement
                }
            }
        }).start();
    }

    /** Ouvre le telechargement de la nouvelle version dans le navigateur. */
    void openUpdate() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(LATEST + "MagicMineDiscover.apk")));
        } catch (Exception ignored) {
            // aucun navigateur disponible
        }
    }

    private void hideBars() {
        // plein ecran immersif
        getWindow().getDecorView().setSystemUiVisibility(5894);
    }
}
