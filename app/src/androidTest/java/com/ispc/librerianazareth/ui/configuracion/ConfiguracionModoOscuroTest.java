package com.ispc.librerianazareth.ui.configuracion;

import static org.junit.Assert.assertEquals;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

import com.ispc.librerianazareth.ConfiguracionActivity;
import com.ispc.librerianazareth.R;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Regresión del bug de modo oscuro: el switch NO debe reaccionar a cambios
 * programáticos del estado (los que hace el sistema al restaurar la vista),
 * porque eso disparaba setDefaultNightMode en cada recreación y provocaba un
 * bucle infinito de recreaciones que "trababa" la pantalla.
 */
@RunWith(AndroidJUnit4.class)
@LargeTest
public class ConfiguracionModoOscuroTest {

    @Rule
    public ActivityScenarioRule<ConfiguracionActivity> activityRule =
            new ActivityScenarioRule<>(ConfiguracionActivity.class);

    @Test
    public void restaurarEstadoDelSwitchNoCambiaModoOscuro() {
        AtomicInteger modoAntes = new AtomicInteger();

        activityRule.getScenario().onActivity(activity -> {
            modoAntes.set(AppCompatDelegate.getDefaultNightMode());

            SwitchCompat switchModoOscuro = activity.findViewById(R.id.switchModoOscuro);
            // Simula lo que hace el sistema al restaurar el estado de la vista
            // (onRestoreInstanceState -> setChecked). NO debe cambiar el tema.
            switchModoOscuro.setChecked(!switchModoOscuro.isChecked());
        });

        int modoDespues = AppCompatDelegate.getDefaultNightMode();
        assertEquals(
                "Restaurar el estado del switch no debe cambiar el modo noche",
                modoAntes.get(), modoDespues);
    }
}
