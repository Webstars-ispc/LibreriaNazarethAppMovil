package com.ispc.librerianazareth;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.ispc.librerianazareth.security.SqlInjectionValidator;

public class ContactoActivity extends BaseActivity {

    private EditText etNombre;
    private EditText etEmail;
    private EditText etAsunto;
    private EditText etMensaje;
    private TextView btnEnviar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacto);

        etNombre = findViewById(R.id.etContactoNombre);
        etEmail = findViewById(R.id.etContactoEmail);
        etAsunto = findViewById(R.id.etContactoAsunto);
        etMensaje = findViewById(R.id.etContactoMensaje);

        btnEnviar = findViewById(R.id.btnEnviarMensaje);
        btnEnviar.setOnClickListener(v -> enviarMensaje());

        setupBottomNavigation(R.id.nav_contacto);
    }

    private void enviarMensaje() {
        String nombre = etNombre.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String asunto = etAsunto.getText().toString().trim();
        String mensaje = etMensaje.getText().toString().trim();

        BaseActivity.limpiarBordesError(etNombre, etEmail, etAsunto, etMensaje);

        boolean faltanCampos = false;
        if (nombre.isEmpty()) {
            BaseActivity.marcarBordeError(etNombre);
            faltanCampos = true;
        }
        if (email.isEmpty()) {
            BaseActivity.marcarBordeError(etEmail);
            faltanCampos = true;
        }
        if (asunto.isEmpty()) {
            BaseActivity.marcarBordeError(etAsunto);
            faltanCampos = true;
        }
        if (mensaje.isEmpty()) {
            BaseActivity.marcarBordeError(etMensaje);
            faltanCampos = true;
        }
        if (faltanCampos) {
            Toast.makeText(this, R.string.msj_campos_obligatorios, Toast.LENGTH_SHORT).show();
            return;
        }

        if (nombre.length() < 3) {
            BaseActivity.marcarBordeError(etNombre);
            Toast.makeText(this, R.string.error_minimo_3, Toast.LENGTH_SHORT).show();
            etNombre.requestFocus();
            return;
        }

        if (asunto.length() < 3) {
            BaseActivity.marcarBordeError(etAsunto);
            Toast.makeText(this, R.string.error_minimo_3, Toast.LENGTH_SHORT).show();
            etAsunto.requestFocus();
            return;
        }

        if (mensaje.length() < 3) {
            BaseActivity.marcarBordeError(etMensaje);
            Toast.makeText(this, R.string.error_minimo_3, Toast.LENGTH_SHORT).show();
            etMensaje.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            BaseActivity.marcarBordeError(etEmail);
            Toast.makeText(this, R.string.msj_email_invalido, Toast.LENGTH_SHORT).show();
            etEmail.requestFocus();
            return;
        }

        if (SqlInjectionValidator.containsSqlInjection(nombre)) {
            BaseActivity.marcarBordeError(etNombre);
            Toast.makeText(this, R.string.error_caracteres_no_permitidos, Toast.LENGTH_SHORT).show();
            etNombre.requestFocus();
            return;
        }

        if (SqlInjectionValidator.containsSqlInjection(asunto)) {
            BaseActivity.marcarBordeError(etAsunto);
            Toast.makeText(this, R.string.error_caracteres_no_permitidos, Toast.LENGTH_SHORT).show();
            etAsunto.requestFocus();
            return;
        }

        if (SqlInjectionValidator.containsSqlInjection(mensaje)) {
            BaseActivity.marcarBordeError(etMensaje);
            Toast.makeText(this, R.string.error_caracteres_no_permitidos, Toast.LENGTH_SHORT).show();
            etMensaje.requestFocus();
            return;
        }

        // TODO: cuando el backend exponga el endpoint de contacto, enviar el mensaje por POST.
        // Por ahora se simula el envio: se muestra "ENVIANDO..." y luego la confirmacion.
        btnEnviar.setEnabled(false);
        btnEnviar.setText(R.string.enviando_mensaje);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            btnEnviar.setEnabled(true);
            btnEnviar.setText(R.string.enviar_mensaje);
            etNombre.setText("");
            etEmail.setText("");
            etAsunto.setText("");
            etMensaje.setText("");
            BaseActivity.limpiarBordesError(etNombre, etEmail, etAsunto, etMensaje);
            Toast.makeText(this, R.string.msj_mensaje_enviado, Toast.LENGTH_SHORT).show();
        }, 1500);
    }
}