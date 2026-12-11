package com.ispc.librerianazareth;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class BaseActivity extends AppCompatActivity {

    protected void setupBottomNavigation(int itemSeleccionado) {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        if (bottomNav == null) return;

        // Asignar listener PRIMERO
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_inicio) {
                if (!(this instanceof MainActivity)) {
                    navegarA(MainActivity.class);
                }
                return true;
            } else if (id == R.id.nav_catalogo) {
                if (!(this instanceof CatalogoActivity)) {
                    navegarA(CatalogoActivity.class);
                }
                return true;
            } else if (id == R.id.nav_configuracion) {
                if (!(this instanceof ConfiguracionActivity)) {
                    navegarA(ConfiguracionActivity.class);
                }
                return true;
            } else if (id == R.id.nav_contacto) {
                if (!(this instanceof ContactoActivity)) {
                    navegarA(ContactoActivity.class);
                }
                return true;
            }
            return false;
        });

        // Marcar el ítem actual SOLO si es válido
        if (itemSeleccionado > 0) {
            bottomNav.setSelectedItemId(itemSeleccionado);
        }
    }

    /**
     * Navega reutilizando la instancia existente de la Activity destino (si está en
     * el back stack) en vez de apilar copias. Evita tener varias MainActivity /
     * ConfiguracionActivity a la vez, lo que agravaba el bucle de recreación.
     */
    private void navegarA(Class<?> destino) {
        Intent intent = new Intent(this, destino);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
    }

    /**
     * En modo oscuro, los botones del AlertDialog heredan el color de acento
     * (azul oscuro) y quedan casi invisibles sobre el fondo oscuro. Este helper
     * los pinta de blanco para que se lean. En modo claro se deja el color del
     * tema (el blanco no se vería sobre el fondo claro).
     */
    protected void aplicarColorBotonesDialogo(AlertDialog dialog) {
        int modo = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (modo != Configuration.UI_MODE_NIGHT_YES) {
            return;
        }
        int blanco = ContextCompat.getColor(this, R.color.white);
        int[] botones = {
                AlertDialog.BUTTON_POSITIVE,
                AlertDialog.BUTTON_NEGATIVE,
                AlertDialog.BUTTON_NEUTRAL
        };
        for (int idBoton : botones) {
            Button boton = dialog.getButton(idBoton);
            if (boton != null) {
                boton.setTextColor(blanco);
            }
        }
    }

    /**
     * Desplaza el contenedor con scroll (ScrollView/NestedScrollView) para que el
     * mensaje de advertencia quede visible, aunque el usuario esté más abajo en el
     * formulario. Sin esto el error aparece arriba, fuera de pantalla, y parece que
     * "no pasó nada" hasta que el usuario sube manualmente la página.
     */
    public static void desplazarAlMensaje(final View mensaje) {
        if (mensaje == null) return;
        // Pequeño retardo para que el scroll ocurra DESPUÉS del posible
        // requestFocus() del campo con error y de la apertura del teclado,
        // garantizando que el mensaje quede visible al final.
        mensaje.postDelayed(() -> {
            Rect rect = new Rect(0, 0,
                    Math.max(mensaje.getWidth(), 1),
                    Math.max(mensaje.getHeight(), 1));
            mensaje.requestRectangleOnScreen(rect, false);
        }, 120);
    }

    /**
     * Pinta el borde del campo (EditText o contenedor) de rojo para que el
     * usuario identifique visualmente cuál es el campo con error.
     */
    public static void marcarBordeError(View campo) {
        if (campo != null) {
            campo.setBackgroundResource(R.drawable.input_fondo_error);
        }
    }

    /**
     * Restaura el borde normal de los campos indicados. Se llama al iniciar una
     * nueva validación o cuando el formulario se envía correctamente.
     */
    public static void limpiarBordesError(View... campos) {
        if (campos == null) return;
        for (View campo : campos) {
            if (campo != null) {
                campo.setBackgroundResource(R.drawable.input_fondo);
            }
        }
    }
}