package com.ispc.librerianazareth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.ispc.librerianazareth.data.local.TokenManager;

public class MainActivity extends BaseActivity {

    private TextView tvBienvenida;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvBienvenida = findViewById(R.id.tvBienvenida);

        // Token + datos del usuario
        TokenManager tokenManager = new TokenManager(this);
        String usuario = tokenManager.getUsername();
        boolean esAdmin = tokenManager.isAdmin();

        android.util.Log.d(
                "ROL_APP",
                "Rol guardado: [" + tokenManager.getRole()
                        + "] | esAdmin: " + esAdmin
        );

        if (usuario != null && !usuario.isEmpty()) {
            tvBienvenida.setText(getString(R.string.main_bienvenido_usuario, usuario));
        } else {
            tvBienvenida.setText(R.string.main_bienvenido);
        }

        // Referencias a los botones del menú
        LinearLayout btnCatalogo      = findViewById(R.id.btnCatalogo);
        LinearLayout btnAgregar       = findViewById(R.id.btnAgregar);
        LinearLayout btnConfiguracion = findViewById(R.id.btnConfiguracion);
        LinearLayout btnContacto      = findViewById(R.id.btnContacto);
        LinearLayout btnUsuarios      = findViewById(R.id.btnUsuarios);
        LinearLayout btnVenta         = findViewById(R.id.btnVenta);

        // Visibilidad según rol
        // - Empleados: no ven "Usuarios"
        if (!esAdmin) {
            btnUsuarios.setVisibility(View.GONE);
        }

        btnCatalogo.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CatalogoActivity.class);
            startActivity(intent);
        });

        btnAgregar.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, FormularioCatalogoActivity.class);
            startActivity(intent);
        });

        btnVenta.setOnClickListener(v -> {
            Intent intent;
            if (esAdmin) {
                intent = new Intent(MainActivity.this, VentasActivity.class);
            } else {
                intent = new Intent(MainActivity.this, VentaActivity.class);
            }
            startActivity(intent);
        });

        btnConfiguracion.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ConfiguracionActivity.class);
            startActivity(intent);
        });

        btnContacto.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ContactoActivity.class);
            startActivity(intent);
        });

        btnUsuarios.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, UsuariosActivity.class);
            startActivity(intent);
        });

        setupBottomNavigation(R.id.nav_inicio);
    }
}