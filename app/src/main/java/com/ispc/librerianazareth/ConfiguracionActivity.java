package com.ispc.librerianazareth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;

import com.ispc.librerianazareth.data.local.TokenManager;
import com.ispc.librerianazareth.security.AuditLogger;

public class ConfiguracionActivity extends BaseActivity {

    private static final String PREFS_AJUSTES = "app_settings";
    private static final String KEY_NOTIFICACIONES = "notificaciones_activadas";
    private static final String KEY_MODO_OSCURO = "modo_oscuro_activado";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_configuracion);

        TextView btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnCerrarSesion.setOnClickListener(v -> confirmarCerrarSesion());

        configurarSwitches();

        setupBottomNavigation(R.id.nav_configuracion);
    }

    private void configurarSwitches() {
        final SharedPreferences prefs = getSharedPreferences(PREFS_AJUSTES, MODE_PRIVATE);

        SwitchCompat switchNotificaciones = findViewById(R.id.switchNotificaciones);
        SwitchCompat switchModoOscuro = findViewById(R.id.switchModoOscuro);

        // Evita que el sistema restaure el estado de los switches al recrear la
        // Activity. Esa restauración llamaba a setChecked(), disparaba el listener
        // y provocaba un bucle infinito de recreaciones (la app se "trababa").
        switchNotificaciones.setSaveEnabled(false);
        switchModoOscuro.setSaveEnabled(false);

        // Cargar estado guardado inicial
        switchNotificaciones.setChecked(prefs.getBoolean(KEY_NOTIFICACIONES, true));
        switchModoOscuro.setChecked(prefs.getBoolean(KEY_MODO_OSCURO, true));

        // Usamos OnClickListener (no OnCheckedChangeListener): así SOLO reaccionamos
        // a toques reales del usuario, nunca a cambios programáticos ni a la
        // restauración del estado de la vista.
        switchNotificaciones.setOnClickListener(v -> {
            boolean isChecked = switchNotificaciones.isChecked();
            prefs.edit().putBoolean(KEY_NOTIFICACIONES, isChecked).apply();
            Toast.makeText(this,
                    isChecked ? getString(R.string.msj_notif_activadas) : getString(R.string.msj_notif_desactivadas),
                    Toast.LENGTH_SHORT).show();
        });

        switchModoOscuro.setOnClickListener(v -> {
            boolean isChecked = switchModoOscuro.isChecked();
            // 1. Guardamos la preferencia
            prefs.edit().putBoolean(KEY_MODO_OSCURO, isChecked).apply();

            // 2. Cambiamos el modo SOLO si es distinto.
            //    setDefaultNightMode ya recrea la pantalla por sí solo.
            int modo = isChecked ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO;
            if (AppCompatDelegate.getDefaultNightMode() != modo) {
                AppCompatDelegate.setDefaultNightMode(modo);
            }
        });
    }

    private void confirmarCerrarSesion() {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_cerrar_sesion)
                .setMessage(R.string.dialog_cerrar_sesion_msg)
                .setPositiveButton(R.string.dialog_cerrar_sesion, (d, which) -> {
                    AuditLogger.log(
                            AuditLogger.Action.LOGOUT,
                            "sesion",
                            AuditLogger.Result.EXITO,
                            "cierre de sesión manual desde configuración"
                    );
                    // Se limpian los tokens y los ajustes locales
                    new TokenManager(this).clear();
                    getSharedPreferences(PREFS_AJUSTES, MODE_PRIVATE).edit().clear().apply();

                    Intent intent = new Intent(ConfiguracionActivity.this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton(R.string.cancelar, null)
                .create();
        dialog.show();
        aplicarColorBotonesDialogo(dialog);
    }
}